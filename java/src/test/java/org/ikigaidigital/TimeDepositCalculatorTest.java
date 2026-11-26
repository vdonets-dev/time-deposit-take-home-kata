package org.ikigaidigital;

import org.ikigaidigital.interest.InterestPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Characterization tests: they pin the behaviour of the original updateBalance
 * implementation so the refactoring can be proven not to change it.
 * A balance of 10,000.00 gives readable monthly interest values:
 * basic 8.33 (8.333 rounded down), student 25.00, premium 41.67 (41.666 rounded up).
 */
class TimeDepositCalculatorTest {

    private static final double BALANCE = 10_000.00;

    private final TimeDepositCalculator calculator = new TimeDepositCalculator();

    @ParameterizedTest(name = "{0} plan, {1} days -> {2}")
    @CsvSource({
            // no plan earns interest during the first 30 days
            "basic,   30,  10000.00",
            "student, 30,  10000.00",
            "premium, 30,  10000.00",
            // basic: 1% p.a. from day 31, no upper limit
            "basic,   31,  10008.33",
            "basic,   3650, 10008.33",
            // student: 3% p.a. from day 31 up to and including day 365
            "student, 31,  10025.00",
            "student, 365, 10025.00",
            "student, 366, 10000.00",
            // premium: 5% p.a. only after day 45
            "premium, 31,  10000.00",
            "premium, 45,  10000.00",
            "premium, 46,  10041.67",
    })
    void appliesOneMonthOfInterestAccordingToPlanAndAge(String planType, int days, double expectedBalance) {
        TimeDeposit deposit = new TimeDeposit(1, planType, BALANCE, days);

        calculator.updateBalance(List.of(deposit));

        assertThat(deposit.getBalance()).isEqualTo(expectedBalance);
    }

    @ParameterizedTest(name = "plan type \"{0}\" earns no interest")
    @CsvSource({"gold", "Basic", "PREMIUM"})
    void leavesBalanceUnchangedForUnknownPlanTypes(String planType) {
        // plan types are matched exactly (case-sensitive); anything else earns nothing
        TimeDeposit deposit = new TimeDeposit(1, planType, BALANCE, 100);

        calculator.updateBalance(List.of(deposit));

        assertThat(deposit.getBalance()).isEqualTo(BALANCE);
    }

    @Test
    void roundsInterestToCentsBeforeAddingItToTheBalance() {
        // 1,234,567.00 * 1% / 12 = 1,028.8058... -> 1,028.81
        TimeDeposit deposit = new TimeDeposit(1, "basic", 1_234_567.00, 45);

        calculator.updateBalance(List.of(deposit));

        assertThat(deposit.getBalance()).isEqualTo(1_235_595.81);
    }

    @Test
    void updatesEveryDepositInTheListIndependently() {
        TimeDeposit basic = new TimeDeposit(1, "basic", BALANCE, 60);
        TimeDeposit student = new TimeDeposit(2, "student", BALANCE, 60);
        TimeDeposit premium = new TimeDeposit(3, "premium", BALANCE, 60);
        TimeDeposit tooYoung = new TimeDeposit(4, "premium", BALANCE, 10);

        calculator.updateBalance(List.of(basic, student, premium, tooYoung));

        assertThat(basic.getBalance()).isEqualTo(10_008.33);
        assertThat(student.getBalance()).isEqualTo(10_025.00);
        assertThat(premium.getBalance()).isEqualTo(10_041.67);
        assertThat(tooYoung.getBalance()).isEqualTo(BALANCE);
    }

    @Test
    void compoundsWhenAppliedOnConsecutiveRuns() {
        TimeDeposit deposit = new TimeDeposit(1, "student", BALANCE, 60);

        calculator.updateBalance(List.of(deposit));
        calculator.updateBalance(List.of(deposit));

        // second month: 10,025.00 * 3% / 12 = 25.0625 -> 25.06
        assertThat(deposit.getBalance()).isEqualTo(10_050.06);
    }

    @Test
    void appliesAdditionalPlansRegisteredAsPolicies() {
        InterestPolicy flatTenPerMonth = new InterestPolicy() {
            public String planType() { return "flat"; }
            public double monthlyInterest(TimeDeposit deposit) { return 10; }
        };
        TimeDepositCalculator extended = new TimeDepositCalculator(List.of(flatTenPerMonth));
        TimeDeposit young = new TimeDeposit(1, "flat", BALANCE, 30);
        TimeDeposit old = new TimeDeposit(2, "flat", BALANCE, 31);

        extended.updateBalance(List.of(young, old));

        // the shared 30-day grace period still applies to new plans
        assertThat(young.getBalance()).isEqualTo(BALANCE);
        assertThat(old.getBalance()).isEqualTo(10_010.00);
    }

    @Test
    void acceptsAnEmptyList() {
        List<TimeDeposit> deposits = new ArrayList<>();

        calculator.updateBalance(deposits);

        assertThat(deposits).isEmpty();
    }
}
