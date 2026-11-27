package org.ikigaidigital;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.ikigaidigital.domain.Cents;
import org.ikigaidigital.domain.interest.InterestPolicy;
import org.ikigaidigital.domain.interest.StandardInterestPolicies;

/**
 * Applies one month of interest to each deposit. All plan rules, including when a plan starts
 * earning, live in {@link InterestPolicy} implementations; this class only picks the policy for a
 * deposit and rounds the interest to cents.
 */
public class TimeDepositCalculator {

  private static final double NO_INTEREST = 0;

  private final Map<String, InterestPolicy> policiesByPlanType;

  /** Kept so existing callers keep working. */
  public TimeDepositCalculator() {
    this(StandardInterestPolicies.all());
  }

  /** Deposits of a plan type without a policy earn nothing. */
  public TimeDepositCalculator(Collection<? extends InterestPolicy> policies) {
    this.policiesByPlanType = indexByPlanType(policies);
  }

  /** Changes the balances in place, as the original did. */
  public void updateBalance(List<TimeDeposit> deposits) {
    deposits.forEach(this::applyMonthlyInterest);
  }

  private void applyMonthlyInterest(TimeDeposit deposit) {
    deposit.setBalance(deposit.getBalance() + roundToCents(calculateMonthlyInterest(deposit)));
  }

  private double calculateMonthlyInterest(TimeDeposit deposit) {
    return switch (policiesByPlanType.get(deposit.getPlanType())) {
      // unknown plan types earn no interest, as in the original implementation
      case null -> NO_INTEREST;
      case InterestPolicy policy -> policy.calculateMonthlyInterest(deposit);
    };
  }

  /** A HashMap, because immutable maps throw on get(null) and a null plan type earns nothing. */
  private static Map<String, InterestPolicy> indexByPlanType(
      Collection<? extends InterestPolicy> policies) {
    return policies.stream()
        .collect(
            Collectors.toMap(
                InterestPolicy::planType,
                Function.identity(),
                TimeDepositCalculator::rejectDuplicatePlanType,
                HashMap::new));
  }

  private static InterestPolicy rejectDuplicatePlanType(
      InterestPolicy first, InterestPolicy second) {
    throw new IllegalArgumentException(
        "More than one interest policy for plan " + first.planType());
  }

  /**
   * Kept exactly as in the original: new BigDecimal(double) rounds the exact binary value, which
   * can differ from Cents.of at a half cent. Changing it would change results.
   */
  private static double roundToCents(double amount) {
    return new BigDecimal(amount).setScale(Cents.SCALE, RoundingMode.HALF_UP).doubleValue();
  }
}
