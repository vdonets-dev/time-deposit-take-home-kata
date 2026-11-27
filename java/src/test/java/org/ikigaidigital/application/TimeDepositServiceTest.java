package org.ikigaidigital.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.application.port.out.TimeDepositRepository;
import org.ikigaidigital.application.port.out.WithdrawalRepository;
import org.ikigaidigital.domain.Withdrawal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Uses in-memory fakes for the outbound ports, so it checks outcomes, not interactions. */
class TimeDepositServiceTest {

  private static final int BATCH_SIZE = 2;
  private static final int DEPOSIT_COUNT = 5;
  private static final double BALANCE = 10_000.00;
  private static final int AGE_EARNING_INTEREST = 60;
  private static final double BASIC_BALANCE_AFTER_ONE_MONTH = 10_008.33;
  private static final BigDecimal WITHDRAWAL_AMOUNT = new BigDecimal("100.00");
  private static final LocalDate WITHDRAWAL_DATE = LocalDate.of(2026, 10, 1);

  /** Withdrawal ids are offset from deposit ids so the two cannot be mixed up in assertions. */
  private static final int WITHDRAWAL_ID_OFFSET = 100;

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
        .allSatisfy(balance -> assertThat(balance).isEqualTo(BASIC_BALANCE_AFTER_ONE_MONTH));
  }

  @Test
  void getAllTimeDeposits_depositsWithWithdrawals_attachesEachDepositsOwn() {
    addBasicDeposits(2);
    Withdrawal first = addWithdrawal(10, 1);
    Withdrawal second = addWithdrawal(11, 1);

    List<TimeDepositWithWithdrawals> result = service.getAllTimeDeposits();

    assertThat(result).extracting(item -> item.deposit().getId()).containsExactly(1, 2);
    assertThat(result.getFirst().withdrawals()).containsExactly(first, second);
    assertThat(result.getLast().withdrawals()).isEmpty();
  }

  @ParameterizedTest(name = "page {0}, size {1} -> deposits {2}")
  @MethodSource("pages")
  void getTimeDeposits_pageAndSize_returnsThatPageWithOnlyItsWithdrawals(
      int page, int size, List<Integer> expectedDepositIds) {
    addBasicDeposits(DEPOSIT_COUNT);
    IntStream.rangeClosed(1, DEPOSIT_COUNT)
        .forEach(depositId -> addWithdrawal(depositId + WITHDRAWAL_ID_OFFSET, depositId));

    List<TimeDepositWithWithdrawals> result = service.getTimeDeposits(new PageRequest(page, size));

    assertThat(result)
        .extracting(item -> item.deposit().getId())
        .containsExactlyElementsOf(expectedDepositIds);
    assertThat(result)
        .flatExtracting(TimeDepositWithWithdrawals::withdrawals)
        .extracting(Withdrawal::timeDepositId)
        .containsExactlyElementsOf(expectedDepositIds);
  }

  static Stream<Arguments> pages() {
    return Stream.of(
        Arguments.of(0, 2, List.of(1, 2)),
        Arguments.of(1, 2, List.of(3, 4)),
        Arguments.of(2, 2, List.of(5)),
        Arguments.of(3, 2, List.of()),
        Arguments.of(0, 10, List.of(1, 2, 3, 4, 5)));
  }

  private void addBasicDeposits(int count) {
    IntStream.rangeClosed(1, count)
        .forEach(
            id -> timeDeposits.add(new TimeDeposit(id, "basic", BALANCE, AGE_EARNING_INTEREST)));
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

  /** Stores copies, like a database would, so the test only sees what was explicitly saved. */
  private static final class InMemoryTimeDeposits implements TimeDepositRepository {

    private final TreeMap<Integer, TimeDeposit> rows = new TreeMap<>();

    void add(TimeDeposit deposit) {
      rows.put(deposit.getId(), copy(deposit));
    }

    List<Double> fetchStoredBalances() {
      return rows.values().stream().map(TimeDeposit::getBalance).toList();
    }

    @Override
    public List<TimeDeposit> findAll() {
      return rows.values().stream().map(InMemoryTimeDeposits::copy).toList();
    }

    @Override
    public List<TimeDeposit> findPage(long offset, int limit) {
      return rows.values().stream()
          .skip(offset)
          .limit(limit)
          .map(InMemoryTimeDeposits::copy)
          .toList();
    }

    @Override
    public List<TimeDeposit> lockBatchAfter(int afterId, int limit) {
      return rows.tailMap(afterId, false).values().stream()
          .limit(limit)
          .map(InMemoryTimeDeposits::copy)
          .toList();
    }

    @Override
    public void saveBalances(List<TimeDeposit> deposits) {
      deposits.forEach(deposit -> rows.get(deposit.getId()).setBalance(deposit.getBalance()));
    }

    private static TimeDeposit copy(TimeDeposit deposit) {
      return new TimeDeposit(
          deposit.getId(), deposit.getPlanType(), deposit.getBalance(), deposit.getDays());
    }
  }
}
