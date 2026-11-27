package org.ikigaidigital.domain.interest;

import org.ikigaidigital.TimeDeposit;

/** Student plan: 3% a year from day 31 up to and including day 365, then nothing. */
public final class StudentInterestPolicy implements InterestPolicy {

  private static final String PLAN_TYPE = "student";
  private static final double ANNUAL_RATE = 0.03;
  private static final int LAST_DAY_WITH_INTEREST = 365;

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
    return days > STANDARD_GRACE_PERIOD_DAYS && days <= LAST_DAY_WITH_INTEREST;
  }
}
