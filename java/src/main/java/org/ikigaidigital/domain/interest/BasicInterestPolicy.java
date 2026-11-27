package org.ikigaidigital.domain.interest;

import org.ikigaidigital.TimeDeposit;

/** Basic plan: 1% a year from day 31, with no upper limit. */
public final class BasicInterestPolicy implements InterestPolicy {

  private static final String PLAN_TYPE = "basic";
  private static final double ANNUAL_RATE = 0.01;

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
    return days > STANDARD_GRACE_PERIOD_DAYS;
  }
}
