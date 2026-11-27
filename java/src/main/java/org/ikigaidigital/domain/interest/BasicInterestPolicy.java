package org.ikigaidigital.domain.interest;

import org.ikigaidigital.TimeDeposit;

/** Basic plan: 1% a year from day 31, with no upper limit. */
public final class BasicInterestPolicy implements InterestPolicy {

  private static final String PLAN_TYPE = "basic";
  private static final double ANNUAL_RATE = 0.01;
  private static final int INTEREST_STARTS_AFTER_DAYS = 30;
  private static final int MONTHS_PER_YEAR = 12;
  private static final double NO_INTEREST = 0;

  @Override
  public String planType() {
    return PLAN_TYPE;
  }

  @Override
  public double calculateMonthlyInterest(TimeDeposit deposit) {
    if (!isEligible(deposit.getDays())) {
      return NO_INTEREST;
    }
    return deposit.getBalance() * ANNUAL_RATE / MONTHS_PER_YEAR;
  }

  private static boolean isEligible(int days) {
    return days > INTEREST_STARTS_AFTER_DAYS;
  }
}
