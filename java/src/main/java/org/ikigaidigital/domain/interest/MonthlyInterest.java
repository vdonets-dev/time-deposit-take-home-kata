package org.ikigaidigital.domain.interest;

import org.ikigaidigital.TimeDeposit;

/** The monthly share of an annual rate, computed in {@code double} as the original calculator. */
final class MonthlyInterest {

  static final double NONE = 0;

  private static final int MONTHS_PER_YEAR = 12;

  private MonthlyInterest() {}

  static double fromAnnualRate(TimeDeposit deposit, double annualRate) {
    return deposit.getBalance() * annualRate / MONTHS_PER_YEAR;
  }
}
