package org.ikigaidigital.adapter.out.persistence;

import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.ikigaidigital.application.port.out.WithdrawalRepository;
import org.ikigaidigital.domain.Withdrawal;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JdbcWithdrawalRepository implements WithdrawalRepository {

  private static final String SELECT_WITHDRAWALS_OF_DEPOSIT_RANGE =
      """
      SELECT id, time_deposit_id, amount, date FROM withdrawals
      WHERE time_deposit_id BETWEEN :firstId AND :lastId
      ORDER BY date, id\
      """;

  private static final RowMapper<Withdrawal> WITHDRAWAL_ROW_MAPPER =
      (resultSet, rowNumber) ->
          new Withdrawal(
              resultSet.getInt("id"),
              resultSet.getInt("time_deposit_id"),
              resultSet.getBigDecimal("amount"),
              resultSet.getObject("date", LocalDate.class));

  private final JdbcClient jdbcClient;

  @Override
  public List<Withdrawal> findByTimeDepositIdBetween(int firstId, int lastId) {
    return jdbcClient
        .sql(SELECT_WITHDRAWALS_OF_DEPOSIT_RANGE)
        .param("firstId", firstId)
        .param("lastId", lastId)
        .query(WITHDRAWAL_ROW_MAPPER)
        .list();
  }
}
