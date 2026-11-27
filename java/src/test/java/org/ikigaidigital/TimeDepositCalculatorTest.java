package org.ikigaidigital;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.ikigaidigital.domain.interest.InterestPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Characterization tests: they pin the behaviour of the original updateBalance implementation so
 * the refactoring can be proven not to change it. A balance of 10,000.00 gives readable monthly
 * interest values: basic 8.33 (8.333 rounded down), student 25.00, premium 41.67 (41.666 rounded
 * up).
 */
class TimeDepositCalculatorTest {

  private static final int DEPOSIT_ID = 1;
  private static final double BALANCE = 10_000.00;

  /** Past every plan's start (45 days for premium) and before the student plan's end (365). */
  private static final int AGE_EARNING_ON_EVERY_PLAN = 60;

  private final TimeDepositCalculator calculator = new TimeDepositCalculator();

  @ParameterizedTest(name = "{0} plan, {1} days -> {2}")
  @CsvSource({
    // no plan earns interest during the first 30 days
    "basic,   29,   10000.00",
    "student, 29,   10000.00",
    "premium, 29,   10000.00",
    "basic,   30,   10000.00",
    "student, 30,   10000.00",
    "premium, 30,   10000.00",
    // basic: 1% p.a. from day 31, no upper limit
    "basic,   31,   10008.33",
    "basic,   3650, 10008.33",
    // student: 3% p.a. from day 31 up to and including day 365
    "student, 31,   10025.00",
    "student, 364,  10025.00",
    "student, 365,  10025.00",
    "student, 366,  10000.00",
    // premium: 5% p.a. only after day 45
    "premium, 31,   10000.00",
    "premium, 44,   10000.00",
    "premium, 45,   10000.00",
    "premium, 46,   10041.67",
  })
  void updateBalance_planAndAge_appliesThatPlansMonthlyInterest(
      String planType, int days, double expectedBalance) {
    TimeDeposit deposit = new TimeDeposit(DEPOSIT_ID, planType, BALANCE, days);

    calculator.updateBalance(List.of(deposit));

    assertThat(deposit.getBalance()).isEqualTo(expectedBalance);
  }

  @ParameterizedTest(name = "plan type \"{0}\" earns no interest")
  @ValueSource(strings = {"gold", "Basic", "PREMIUM", ""})
  void updateBalance_unknownPlanType_leavesBalanceUnchanged(String planType) {
    // plan types are matched exactly (case-sensitive); anything else earns nothing
    TimeDeposit deposit = new TimeDeposit(DEPOSIT_ID, planType, BALANCE, AGE_EARNING_ON_EVERY_PLAN);

    calculator.updateBalance(List.of(deposit));

    assertThat(deposit.getBalance()).isEqualTo(BALANCE);
  }

  @ParameterizedTest(name = "null plan type at {0} days leaves the balance unchanged")
  @ValueSource(ints = {29, 30})
  void updateBalance_nullPlanTypeInGracePeriod_leavesBalanceUnchanged(int days) {
    // the original read the plan type only after day 30
    TimeDeposit deposit = new TimeDeposit(DEPOSIT_ID, null, BALANCE, days);

    calculator.updateBalance(List.of(deposit));

    assertThat(deposit.getBalance()).isEqualTo(BALANCE);
  }

  @Test
  void updateBalance_nullPlanTypeAfterGracePeriod_throwsNullPointerException() {
    // the original failed on the plan type comparison here
    TimeDeposit deposit = new TimeDeposit(DEPOSIT_ID, null, BALANCE, 31);
    List<TimeDeposit> deposits = List.of(deposit);

    assertThatThrownBy(() -> calculator.updateBalance(deposits))
        .isInstanceOf(NullPointerException.class);
  }

  @ParameterizedTest(name = "{0} plan, balance {1} -> {2}")
  @CsvSource({
    // 1,234,567.00 * 1% / 12 = 1,028.8058... -> 1,028.81
    "basic,   1234567.00, 1235595.81",
    // 12,345.67 * 3% / 12 = 30.864175 -> 30.86
    "student, 12345.67,   12376.53",
    // 6.00 * 3% / 12 = 0.015, held by a double as 0.01499999... -> 0.01. The original rounds the
    // exact binary value, so a decimal half-cent rounds down here (decimal half-up would give
    // 0.02).
    "student, 6.00,       6.01",
  })
  void updateBalance_fractionalInterest_roundsHalfUpToCents(
      String planType, double balance, double expectedBalance) {
    TimeDeposit deposit = new TimeDeposit(DEPOSIT_ID, planType, balance, AGE_EARNING_ON_EVERY_PLAN);

    calculator.updateBalance(List.of(deposit));

    assertThat(deposit.getBalance()).isEqualTo(expectedBalance);
  }

  @Test
  void updateBalance_severalDeposits_updatesEachIndependently() {
    TimeDeposit basic = new TimeDeposit(1, "basic", BALANCE, AGE_EARNING_ON_EVERY_PLAN);
    TimeDeposit student = new TimeDeposit(2, "student", BALANCE, AGE_EARNING_ON_EVERY_PLAN);
    TimeDeposit premium = new TimeDeposit(3, "premium", BALANCE, AGE_EARNING_ON_EVERY_PLAN);
    TimeDeposit inGracePeriod = new TimeDeposit(4, "premium", BALANCE, 10);

    calculator.updateBalance(List.of(basic, student, premium, inGracePeriod));

    assertThat(basic.getBalance()).isEqualTo(10_008.33);
    assertThat(student.getBalance()).isEqualTo(10_025.00);
    assertThat(premium.getBalance()).isEqualTo(10_041.67);
    assertThat(inGracePeriod.getBalance()).isEqualTo(BALANCE);
  }

  @ParameterizedTest(name = "{0} monthly run(s) -> {1}")
  @CsvSource({
    "1, 10025.00",
    // second month: 10,025.00 * 3% / 12 = 25.0625 -> 25.06
    "2, 10050.06",
    // third month: 10,050.06 * 3% / 12 = 25.12515 -> 25.13; the double sum is 10075.189999999999,
    // binary noise from the original arithmetic (the database still stores exactly 10075.19)
    "3, 10075.189999999999",
  })
  void updateBalance_consecutiveRuns_compoundsInterest(int runs, double expectedBalance) {
    TimeDeposit deposit =
        new TimeDeposit(DEPOSIT_ID, "student", BALANCE, AGE_EARNING_ON_EVERY_PLAN);

    IntStream.range(0, runs).forEach(run -> calculator.updateBalance(List.of(deposit)));

    assertThat(deposit.getBalance()).isEqualTo(expectedBalance);
  }

  @ParameterizedTest(name = "custom plan at {0} days earns its own 10.00")
  @ValueSource(ints = {1, 30, 366})
  void updateBalance_customPolicy_appliesItsOwnRule(int days) {
    // a new plan brings its own rules, including whether it has a grace period
    TimeDepositCalculator extended = new TimeDepositCalculator(List.of(new FlatTenPolicy()));
    TimeDeposit deposit = new TimeDeposit(DEPOSIT_ID, FlatTenPolicy.PLAN_TYPE, BALANCE, days);

    extended.updateBalance(List.of(deposit));

    assertThat(deposit.getBalance()).isEqualTo(10_010.00);
  }

  @ParameterizedTest(name = "two {0} policies are rejected")
  @MethodSource("org.ikigaidigital.domain.interest.StandardInterestPolicies#all")
  void constructor_duplicatePlanType_throwsIllegalArgumentException(InterestPolicy policy) {
    List<InterestPolicy> duplicated = List.of(policy, policy);

    assertThatThrownBy(() -> new TimeDepositCalculator(duplicated))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining(policy.planType());
  }

  @Test
  void updateBalance_emptyList_doesNothing() {
    List<TimeDeposit> deposits = new ArrayList<>();

    calculator.updateBalance(deposits);

    assertThat(deposits).isEmpty();
  }

  private static final class FlatTenPolicy implements InterestPolicy {

    static final String PLAN_TYPE = "flat";
    private static final double MONTHLY_INTEREST = 10;

    @Override
    public String planType() {
      return PLAN_TYPE;
    }

    @Override
    public double calculateMonthlyInterest(TimeDeposit deposit) {
      return MONTHLY_INTEREST;
    }
  }
}
