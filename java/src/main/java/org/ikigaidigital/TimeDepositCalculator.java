package org.ikigaidigital;

import org.ikigaidigital.interest.BasicInterestPolicy;
import org.ikigaidigital.interest.InterestPolicy;
import org.ikigaidigital.interest.PremiumInterestPolicy;
import org.ikigaidigital.interest.StudentInterestPolicy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Applies one month of interest to each deposit. Plan-specific rules live in
 * {@link InterestPolicy} implementations; this class owns the rules shared by
 * every plan: the grace period and rounding interest to cents.
 */
public class TimeDepositCalculator {

    /**
     * Assumption: the requirement says no interest for the first 30 days "for any
     * existing plans", so the grace period is applied centrally. A future plan with a
     * different grace period would move this check into the policies.
     */
    private static final int GRACE_PERIOD_DAYS = 30;

    private final Map<String, InterestPolicy> policiesByPlanType;

    /** Kept so existing callers keep working; registers the basic, student and premium plans. */
    public TimeDepositCalculator() {
        this(List.of(new BasicInterestPolicy(), new StudentInterestPolicy(), new PremiumInterestPolicy()));
    }

    public TimeDepositCalculator(List<InterestPolicy> policies) {
        // toMap rejects two policies for the same plan type
        this.policiesByPlanType = policies.stream()
                .collect(Collectors.toMap(InterestPolicy::planType, Function.identity()));
    }

    public void updateBalance(List<TimeDeposit> xs) {
        xs.forEach(deposit -> deposit.setBalance(deposit.getBalance() + roundToCents(monthlyInterest(deposit))));
    }

    private double monthlyInterest(TimeDeposit deposit) {
        return switch (policiesByPlanType.get(deposit.getPlanType())) {
            // unknown plan types earn no interest, as in the original implementation
            case null -> 0;
            case InterestPolicy policy when deposit.getDays() <= GRACE_PERIOD_DAYS -> 0;
            case InterestPolicy policy -> policy.monthlyInterest(deposit);
        };
    }

    private static double roundToCents(double amount) {
        return new BigDecimal(amount).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
