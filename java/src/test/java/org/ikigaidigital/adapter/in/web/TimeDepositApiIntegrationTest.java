package org.ikigaidigital.adapter.in.web;

import org.ikigaidigital.PostgresContainerConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full stack: HTTP contract, application service, SQL and Flyway schema on a real PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresContainerConfiguration.class)
class TimeDepositApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void insertDeposits() {
        jdbcClient.sql("DELETE FROM withdrawals").update();
        jdbcClient.sql("DELETE FROM time_deposits").update();
        jdbcClient.sql("""
                INSERT INTO time_deposits (id, plan_type, days, balance) VALUES
                    (1, 'basic', 45, 10000.00),
                    (2, 'student', 400, 10000.00),
                    (3, 'premium', 46, 10000.00)
                """).update();
        jdbcClient.sql("""
                INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES
                    (1, 1, 250.00, '2026-11-01'),
                    (2, 1, 100.50, '2026-10-01')
                """).update();
    }

    @Test
    void getReturnsAllDepositsWithTheirWithdrawals() throws Exception {
        mockMvc.perform(get("/time-deposits"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {"id": 1, "planType": "basic", "balance": 10000.00, "days": 45, "withdrawals": [
                            {"id": 2, "amount": 100.50, "date": "2026-10-01"},
                            {"id": 1, "amount": 250.00, "date": "2026-11-01"}
                          ]},
                          {"id": 2, "planType": "student", "balance": 10000.00, "days": 400, "withdrawals": []},
                          {"id": 3, "planType": "premium", "balance": 10000.00, "days": 46, "withdrawals": []}
                        ]
                        """, true));
    }

    @Test
    void postAppliesOneMonthOfInterestAndPersistsTheNewBalances() throws Exception {
        mockMvc.perform(post("/time-deposits/balance-updates"))
                .andExpect(status().isNoContent());

        assertThat(storedBalance(1)).isEqualByComparingTo("10008.33");
        assertThat(storedBalance(2)).isEqualByComparingTo("10000.00");
        assertThat(storedBalance(3)).isEqualByComparingTo("10041.67");
        mockMvc.perform(get("/time-deposits"))
                .andExpect(jsonPath("$[0].balance").value(10008.33));
    }

    private BigDecimal storedBalance(int id) {
        return jdbcClient.sql("SELECT balance FROM time_deposits WHERE id = ?").param(id)
                .query(BigDecimal.class).single();
    }
}
