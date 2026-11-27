package org.ikigaidigital.adapter.out.persistence;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.application.port.out.TimeDepositRepository;
import org.ikigaidigital.domain.Cents;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JdbcTimeDepositRepository implements TimeDepositRepository {

  private static final String SELECT_DEPOSITS =
      "SELECT id, plan_type, balance, days FROM time_deposits";

  private static final String UPDATE_BALANCE =
      "UPDATE time_deposits SET balance = :balance WHERE id = :id";

  private static final RowMapper<TimeDeposit> TIME_DEPOSIT_ROW_MAPPER =
      (resultSet, rowNumber) ->
          new TimeDeposit(
              resultSet.getInt("id"),
              resultSet.getString("plan_type"),
              resultSet.getBigDecimal("balance").doubleValue(),
              resultSet.getInt("days"));

  private final JdbcClient jdbcClient;
  private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

  @Override
  public List<TimeDeposit> findAll() {
    return jdbcClient.sql(SELECT_DEPOSITS + " ORDER BY id").query(TIME_DEPOSIT_ROW_MAPPER).list();
  }

  @Override
  public List<TimeDeposit> findPage(long offset, int limit) {
    return jdbcClient
        .sql(SELECT_DEPOSITS + " ORDER BY id LIMIT :limit OFFSET :offset")
        .param("limit", limit)
        .param("offset", offset)
        .query(TIME_DEPOSIT_ROW_MAPPER)
        .list();
  }

  @Override
  public List<TimeDeposit> lockBatchAfter(int afterId, int limit) {
    // keyset pagination: an index seek on the primary key, however far into the table
    return jdbcClient
        .sql(SELECT_DEPOSITS + " WHERE id > :afterId ORDER BY id LIMIT :limit FOR UPDATE")
        .param("afterId", afterId)
        .param("limit", limit)
        .query(TIME_DEPOSIT_ROW_MAPPER)
        .list();
  }

  @Override
  public void saveBalances(List<TimeDeposit> deposits) {
    namedParameterJdbcTemplate.batchUpdate(
        UPDATE_BALANCE,
        deposits.stream()
            .map(JdbcTimeDepositRepository::toBalanceParameters)
            .toArray(SqlParameterSource[]::new));
  }

  private static SqlParameterSource toBalanceParameters(TimeDeposit deposit) {
    return new MapSqlParameterSource()
        .addValue("balance", Cents.of(deposit.getBalance()))
        .addValue("id", deposit.getId());
  }
}
