package org.ikigaidigital;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.ikigaidigital.domain.interest.InterestPolicy;
import org.ikigaidigital.domain.interest.StandardInterestPolicies;

/**
 * Applies one month of interest to each deposit. All plan rules, including when a plan starts
 * earning, live in {@link InterestPolicy} implementations; this class only picks the policy for a
 * deposit and rounds the interest to cents.
 *
 * <p>Like {@link TimeDeposit}, it stays in its original package so existing callers keep working;
 * {@code ArchitectureTest} treats both as domain classes.
 */
public class TimeDepositCalculator {

  private static final int CENT_SCALE = 2;
  private static final int GRACE_PERIOD_DAYS = 30;

  private final Map<String, InterestPolicy> policiesByPlanType;

  /** Kept so existing callers keep working. */
  public TimeDepositCalculator() {
    this(StandardInterestPolicies.all());
  }

  /** Deposits of a plan type without a policy earn nothing. */
  public TimeDepositCalculator(Collection<? extends InterestPolicy> policies) {
    this.policiesByPlanType =
        policies.stream()
            .collect(
                Collectors.toUnmodifiableMap(
                    InterestPolicy::planType,
                    Function.identity(),
                    TimeDepositCalculator::rejectDuplicatePlanType));
  }

  /** Changes the balances in place, as the original did. */
  public void updateBalance(List<TimeDeposit> deposits) {
    deposits.forEach(this::applyMonthlyInterest);
  }

  /** Returns the monthly interest rounded to cents using the original calculation. */
  public BigDecimal calculateMonthlyInterest(TimeDeposit deposit) {
    String planType = deposit.getPlanType();
    // Kept from the original, which read the plan type only after day 30: a null type earns
    // nothing in the first 30 days and throws afterwards.
    if (planType == null && deposit.getDays() <= GRACE_PERIOD_DAYS) {
      return BigDecimal.ZERO;
    }
    InterestPolicy policy = policiesByPlanType.get(planType);
    if (policy == null) {
      return BigDecimal.ZERO;
    }
    return new BigDecimal(policy.calculateMonthlyInterest(deposit))
        .setScale(CENT_SCALE, RoundingMode.HALF_UP);
  }

  private void applyMonthlyInterest(TimeDeposit deposit) {
    BigDecimal interest = calculateMonthlyInterest(deposit);
    deposit.setBalance(deposit.getBalance() + interest.doubleValue());
  }

  private static InterestPolicy rejectDuplicatePlanType(
      InterestPolicy first, InterestPolicy second) {
    throw new IllegalArgumentException(
        "More than one interest policy for plan " + first.planType());
  }
}
