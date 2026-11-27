package org.ikigaidigital.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.IntStream;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.application.port.out.TimeDepositRepository;
import org.ikigaidigital.application.port.out.WithdrawalRepository;
import org.ikigaidigital.domain.StoredTimeDeposit;
import org.ikigaidigital.domain.Withdrawal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Uses in-memory fakes for the outbound ports, so it checks outcomes, not interactions. */
class TimeDepositServiceTest {

  private static final int BATCH_SIZE = 2;
  private static final BigDecimal BALANCE = new BigDecimal("10000.00");
  private static final int AGE_EARNING_INTEREST = 60;
  private static final BigDecimal BASIC_BALANCE_AFTER_ONE_MONTH = new BigDecimal("10008.33");
  private static final BigDecimal WITHDRAWAL_AMOUNT = new BigDecimal("100.00");
  private static final LocalDate WITHDRAWAL_DATE = LocalDate.of(2026, 10, 1);

  private final InMemoryTimeDeposits timeDeposits = new InMemoryTimeDeposits();
  private final List<Withdrawal> withdrawals = new ArrayList<>();
  private final WithdrawalRepository withdrawalRepository = this::findWithdrawalsOfDepositRange;

  private final TimeDepositService service =
      new TimeDepositService(
          timeDeposits,
          withdrawalRepository,
          new TimeDepositCalculator(),
          new BalanceUpdateProperties(BATCH_SIZE));

  @ParameterizedTest(name = "{0} deposit(s) with a batch size of 2")
  @ValueSource(ints = {0, 1, 2, 3, 5})
  void updateAllBalances_depositCountAroundBatchSize_updatesEveryDeposit(int depositCount) {
    addBasicDeposits(depositCount);

    service.updateAllBalances();

    assertThat(timeDeposits.fetchStoredBalances())
        .hasSize(depositCount)
        .allSatisfy(
            balance -> assertThat(balance).isEqualByComparingTo(BASIC_BALANCE_AFTER_ONE_MONTH));
  }

  @Test
  void getAllTimeDeposits_depositsWithWithdrawals_attachesEachDepositsOwn() {
    addBasicDeposits(2);
    Withdrawal first = addWithdrawal(10, 1);
    Withdrawal second = addWithdrawal(11, 1);

    List<TimeDepositWithWithdrawals> result = service.getAllTimeDeposits();

    assertThat(result).extracting(item -> item.deposit().id()).containsExactly(1, 2);
    assertThat(result.getFirst().withdrawals()).containsExactly(first, second);
    assertThat(result.getLast().withdrawals()).isEmpty();
  }

  private void addBasicDeposits(int count) {
    IntStream.rangeClosed(1, count)
        .forEach(
            id ->
                timeDeposits.add(
                    new StoredTimeDeposit(id, "basic", BALANCE, AGE_EARNING_INTEREST)));
  }

  private Withdrawal addWithdrawal(int id, int timeDepositId) {
    Withdrawal withdrawal = new Withdrawal(id, timeDepositId, WITHDRAWAL_AMOUNT, WITHDRAWAL_DATE);
    withdrawals.add(withdrawal);
    return withdrawal;
  }

  private List<Withdrawal> findWithdrawalsOfDepositRange(int firstId, int lastId) {
    return withdrawals.stream()
        .filter(withdrawal -> isBetween(withdrawal.timeDepositId(), firstId, lastId))
        .toList();
  }

  private static boolean isBetween(int value, int first, int last) {
    return value >= first && value <= last;
  }

  private static final class InMemoryTimeDeposits implements TimeDepositRepository {

    private final TreeMap<Integer, StoredTimeDeposit> rows = new TreeMap<>();

    void add(StoredTimeDeposit deposit) {
      rows.put(deposit.id(), deposit);
    }

    List<BigDecimal> fetchStoredBalances() {
      return rows.values().stream().map(StoredTimeDeposit::balance).toList();
    }

    @Override
    public List<StoredTimeDeposit> findAll() {
      return List.copyOf(rows.values());
    }

    @Override
    public List<StoredTimeDeposit> lockBatchAfter(long afterId, int limit) {
      return rows.values().stream().filter(deposit -> deposit.id() > afterId).limit(limit).toList();
    }

    @Override
    public void saveBalances(List<StoredTimeDeposit> deposits) {
      deposits.forEach(this::add);
    }
  }
}
