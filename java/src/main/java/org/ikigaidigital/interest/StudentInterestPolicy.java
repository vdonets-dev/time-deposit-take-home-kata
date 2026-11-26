package org.ikigaidigital.interest;

import org.ikigaidigital.TimeDeposit;

/** Student plan: 3% per year, but only during the first year (up to and including day 365). */
public final class StudentInterestPolicy implements InterestPolicy {

    private static final double ANNUAL_RATE = 0.03;
    private static final int LAST_DAY_WITH_INTEREST = 365;

    @Override
    public String planType() {
        return "student";
    }

    @Override
    public double monthlyInterest(TimeDeposit deposit) {
        if (deposit.getDays() > LAST_DAY_WITH_INTEREST) {
            return 0;
        }
        return deposit.getBalance() * ANNUAL_RATE / MONTHS_PER_YEAR;
    }
}
