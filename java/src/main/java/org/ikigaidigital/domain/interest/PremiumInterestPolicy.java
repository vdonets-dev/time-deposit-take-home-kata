package org.ikigaidigital.domain.interest;

import org.ikigaidigital.TimeDeposit;

/** Premium plan: 5% a year from day 46, with no upper limit. */
public final class PremiumInterestPolicy implements InterestPolicy {

  private static final String PLAN_TYPE = "premium";
  private static final double ANNUAL_RATE = 0.05;

  /** Later than the standard grace period, so it replaces it here. */
  private static final int INTEREST_STARTS_AFTER_DAYS = 45;

  @Override
  public String planType() {
    return PLAN_TYPE;
  }

  @Override
  public double calculateMonthlyInterest(TimeDeposit deposit) {
    if (!isEligible(deposit.getDays())) {
      return MonthlyInterest.NONE;
    }
    return MonthlyInterest.fromAnnualRate(deposit, ANNUAL_RATE);
  }

  private static boolean isEligible(int days) {
    return days > INTEREST_STARTS_AFTER_DAYS;
  }
}
