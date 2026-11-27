package org.ikigaidigital.adapter.in.web;

import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.ikigaidigital.PostgresContainerConfiguration;
import org.ikigaidigital.adapter.in.web.api.model.TimeDepositDto;
import org.ikigaidigital.application.port.in.UpdateAllBalancesUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Full stack: HTTP contract, application service, SQL and Flyway schema on a real PostgreSQL. A
 * batch size of 2 makes the three deposits span two batches.
 */
@SpringBootTest(properties = "time-deposits.balance-update.batch-size=2")
@AutoConfigureMockMvc
@Import(PostgresContainerConfiguration.class)
class TimeDepositApiIntegrationTest {

  private static final String TIME_DEPOSITS = "/time-deposits";
  private static final String BALANCE_UPDATES = "/time-deposits/balance-updates";
  private static final Duration TIMEOUT = Duration.ofSeconds(10);
  private static final Duration LOCK_POLL_INTERVAL = Duration.ofMillis(20);

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @Autowired private JdbcClient jdbcClient;

  @Autowired private UpdateAllBalancesUseCase updateAllBalances;

  @Autowired private TransactionTemplate transactionTemplate;

  @BeforeEach
  void insertTestDeposits() {
    jdbcClient.sql("DELETE FROM withdrawals").update();
    jdbcClient.sql("DELETE FROM time_deposits").update();
    jdbcClient
        .sql(
            """
            INSERT INTO time_deposits (id, plan_type, days, balance) VALUES
                (1, 'basic', 45, 10000.00),
                (2, 'student', 400, 10000.00),
                (3, 'premium', 46, 10000.00)
            """)
        .update();
    jdbcClient
        .sql(
            """
            INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES
                (1, 1, 250.00, '2026-11-01'),
                (2, 1, 100.50, '2026-10-01'),
                (3, 3, 75.00, '2026-09-15')
            """)
        .update();
  }

  @Test
  void getAllTimeDeposits_returnsAllDepositsWithWithdrawals() throws Exception {
    mockMvc
        .perform(get(TIME_DEPOSITS))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    [
                      {"id": 1, "planType": "basic", "balance": 10000.00, "days": 45,
                       "withdrawals": [
                         {"id": 2, "amount": 100.50, "date": "2026-10-01"},
                         {"id": 1, "amount": 250.00, "date": "2026-11-01"}
                       ]},
                      {"id": 2, "planType": "student", "balance": 10000.00, "days": 400,
                       "withdrawals": []},
                      {"id": 3, "planType": "premium", "balance": 10000.00, "days": 46,
                       "withdrawals": [
                         {"id": 3, "amount": 75.00, "date": "2026-09-15"}
                       ]}
                    ]
                    """,
                    true));
  }

  @Test
  void getAllTimeDeposits_emptyDatabase_returnsEmptyList() throws Exception {
    jdbcClient.sql("DELETE FROM withdrawals").update();
    jdbcClient.sql("DELETE FROM time_deposits").update();

    mockMvc
        .perform(get(TIME_DEPOSITS))
        .andExpect(status().isOk())
        .andExpect(content().json("[]", true));
  }

  @Test
  void getAllTimeDeposits_largeBalance_returnsExactAmount() throws Exception {
    jdbcClient.sql("UPDATE time_deposits SET balance = 100000000000000.01 WHERE id = 1").update();

    byte[] json =
        mockMvc
            .perform(get(TIME_DEPOSITS))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsByteArray();

    TimeDepositDto[] deposits = objectMapper.readValue(json, TimeDepositDto[].class);
    assertThat(deposits[0].getBalance()).isEqualByComparingTo("100000000000000.01");
  }

  @ParameterizedTest(name = "{0}, day {1}: {2} -> {3}")
  @CsvSource({
    // no interest: the balance survives the round trip through updateBalance's double
    "basic, 1, 12345.67, 12345.67",
    // 10.288... rounds to 10.29 and comes back as exact cents
    "basic, 31, 12345.67, 12355.96",
    // a billion still keeps every cent through the double
    "premium, 46, 1000000000.00, 1004166666.67",
    // 0.015 rounds to 0.01, as in the original (see TimeDepositCalculatorTest)
    "student, 31, 6.00, 6.01"
  })
  void postBalanceUpdates_decimalPrincipal_addsRoundedInterest(
      String plan, int days, BigDecimal balance, BigDecimal expected) throws Exception {
    jdbcClient
        .sql(
            "UPDATE time_deposits SET plan_type=:plan, days=:days, balance=:balance WHERE"
                + " id=1")
        .param("plan", plan)
        .param("days", days)
        .param("balance", balance)
        .update();

    mockMvc.perform(post(BALANCE_UPDATES)).andExpect(status().isNoContent());

    assertThat(fetchStoredBalance(1)).isEqualByComparingTo(expected);
  }

  @Test
  void postBalanceUpdates_minimumIntegerId_updatesFirstDeposit() throws Exception {
    jdbcClient
        .sql(
            "INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (:id, 'basic',"
                + " 31, 10000)")
        .param("id", Integer.MIN_VALUE)
        .update();

    mockMvc.perform(post(BALANCE_UPDATES)).andExpect(status().isNoContent());

    assertThat(fetchStoredBalance(Integer.MIN_VALUE)).isEqualByComparingTo("10008.33");
  }

  @Test
  void postBalanceUpdates_secondBatchOverflows_rollsBackEarlierBalances() {
    // Deposit 3 is alone in the second batch. Adding its interest exceeds NUMERIC(19,2).
    BigDecimal maximumBalance = new BigDecimal("99999999999999999.99");
    jdbcClient
        .sql("UPDATE time_deposits SET balance=:balance WHERE id=3")
        .param("balance", maximumBalance)
        .update();

    assertThatThrownBy(() -> mockMvc.perform(post(BALANCE_UPDATES)))
        .isInstanceOf(ServletException.class)
        .hasCauseInstanceOf(DataIntegrityViolationException.class);

    assertThat(fetchStoredBalance(1)).isEqualByComparingTo("10000.00");
    assertThat(fetchStoredBalance(2)).isEqualByComparingTo("10000.00");
    assertThat(fetchStoredBalance(3)).isEqualByComparingTo(maximumBalance);
  }

  @Test
  void postBalanceUpdates_appliesOneMonthOfInterestAndPersistsIt() throws Exception {
    mockMvc.perform(post(BALANCE_UPDATES)).andExpect(status().isNoContent());

    assertThat(fetchStoredBalance(1)).isEqualByComparingTo("10008.33");
    assertThat(fetchStoredBalance(2)).isEqualByComparingTo("10000.00");
    assertThat(fetchStoredBalance(3)).isEqualByComparingTo("10041.67");
  }

  @Test
  void updateAllBalances_concurrentRuns_eachAppliesFullMonth() throws Exception {
    runSecondUpdateWhileFirstHoldsItsTransaction();

    assertThat(fetchStoredBalance(1)).isEqualByComparingTo("10016.67");
    assertThat(fetchStoredBalance(2)).isEqualByComparingTo("10000.00");
    assertThat(fetchStoredBalance(3)).isEqualByComparingTo("10083.51");
  }

  /**
   * Starts the first run and keeps its transaction open, starts the second run, waits until the
   * second is blocked on a database lock, and only then lets the first commit.
   */
  private void runSecondUpdateWhileFirstHoldsItsTransaction() throws Exception {
    CountDownLatch firstRunUpdated = new CountDownLatch(1);
    CountDownLatch releaseFirstRun = new CountDownLatch(1);

    try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
      final Future<?> firstRun =
          executor.submit(() -> updateAndHoldTransaction(firstRunUpdated, releaseFirstRun));
      awaitWithinTimeout(firstRunUpdated);

      final Future<?> secondRun =
          executor.submit(
              () ->
                  transactionTemplate.executeWithoutResult(
                      status -> {
                        jdbcClient
                            .sql("SET LOCAL application_name = 'deposit-concurrency-test'")
                            .update();
                        updateAllBalances.updateAllBalances();
                      }));
      awaitSessionBlockedOnLock();
      releaseFirstRun.countDown();

      firstRun.get(TIMEOUT.toMillis(), MILLISECONDS);
      secondRun.get(TIMEOUT.toMillis(), MILLISECONDS);
    }
  }

  private void updateAndHoldTransaction(CountDownLatch updated, CountDownLatch release) {
    transactionTemplate.executeWithoutResult(
        status -> {
          updateAllBalances.updateAllBalances();
          updated.countDown();
          awaitUninterruptibly(release);
        });
  }

  private void awaitSessionBlockedOnLock() throws InterruptedException {
    Instant deadline = Instant.now().plus(TIMEOUT);
    while (countSessionsWaitingForLock() == 0) {
      assertThat(Instant.now()).as("second run never waited for a lock").isBefore(deadline);
      Thread.sleep(LOCK_POLL_INTERVAL);
    }
  }

  private int countSessionsWaitingForLock() {
    return jdbcClient
        .sql(
            "SELECT count(*) FROM pg_stat_activity WHERE application_name ="
                + " 'deposit-concurrency-test' AND wait_event_type = 'Lock'")
        .query(Integer.class)
        .single();
  }

  private static void awaitWithinTimeout(CountDownLatch latch) throws InterruptedException {
    assertThat(latch.await(TIMEOUT.toMillis(), MILLISECONDS)).as("latch released").isTrue();
  }

  private static void awaitUninterruptibly(CountDownLatch latch) {
    try {
      awaitWithinTimeout(latch);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
  }

  private BigDecimal fetchStoredBalance(int id) {
    return jdbcClient
        .sql("SELECT balance FROM time_deposits WHERE id = :id")
        .param("id", id)
        .query(BigDecimal.class)
        .single();
  }
}
