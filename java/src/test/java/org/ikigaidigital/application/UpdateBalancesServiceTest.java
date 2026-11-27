package org.ikigaidigital.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.stream.IntStream;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.domain.StoredTimeDeposit;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class UpdateBalancesServiceTest {

  private static final int BATCH_SIZE = 2;
  private static final BigDecimal BALANCE = new BigDecimal("10000.00");
  private static final int AGE_EARNING_INTEREST = 60;
  private static final BigDecimal BALANCE_AFTER_ONE_MONTH = new BigDecimal("10008.33");

  private final InMemoryTimeDeposits timeDeposits = new InMemoryTimeDeposits();
  private final UpdateBalancesService service =
      new UpdateBalancesService(
          timeDeposits, new TimeDepositCalculator(), new BalanceUpdateProperties(BATCH_SIZE));

  @ParameterizedTest(name = "{0} deposit(s) with a batch size of 2")
  @ValueSource(ints = {0, 1, 2, 3, 5})
  void updateAllBalances_depositCountAroundBatchSize_updatesEveryDeposit(int depositCount) {
    IntStream.rangeClosed(1, depositCount)
        .forEach(
            id ->
                timeDeposits.add(
                    new StoredTimeDeposit(id, "basic", BALANCE, AGE_EARNING_INTEREST)));

    service.updateAllBalances();

    assertThat(timeDeposits.findAll())
        .hasSize(depositCount)
        .allSatisfy(
            deposit -> assertThat(deposit.balance()).isEqualByComparingTo(BALANCE_AFTER_ONE_MONTH));
  }
}
