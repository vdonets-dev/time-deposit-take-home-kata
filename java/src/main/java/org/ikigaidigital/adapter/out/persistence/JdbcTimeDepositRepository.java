package org.ikigaidigital.adapter.out.persistence;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.application.port.out.TimeDepositRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Repository
class JdbcTimeDepositRepository implements TimeDepositRepository {

    private final JdbcClient jdbcClient;
    private final JdbcTemplate jdbcTemplate;

    JdbcTimeDepositRepository(JdbcClient jdbcClient, JdbcTemplate jdbcTemplate) {
        this.jdbcClient = jdbcClient;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<TimeDeposit> findAll() {
        return jdbcClient.sql("SELECT id, plan_type, balance, days FROM time_deposits ORDER BY id")
                .query((rs, rowNum) -> new TimeDeposit(
                        rs.getInt("id"),
                        rs.getString("plan_type"),
                        rs.getBigDecimal("balance").doubleValue(),
                        rs.getInt("days")))
                .list();
    }

    @Override
    public void saveBalances(List<TimeDeposit> deposits) {
        jdbcTemplate.batchUpdate("UPDATE time_deposits SET balance = ? WHERE id = ?", deposits, deposits.size(),
                (statement, deposit) -> {
                    statement.setBigDecimal(1, toCents(deposit.getBalance()));
                    statement.setInt(2, deposit.getId());
                });
    }

    /**
     * TimeDeposit keeps its balance as a double, so a sum such as 0.1 + 0.2 can carry
     * binary noise (0.30000000000000004). The column stores exact cents.
     */
    private static BigDecimal toCents(double balance) {
        return BigDecimal.valueOf(balance).setScale(2, RoundingMode.HALF_UP);
    }
}
