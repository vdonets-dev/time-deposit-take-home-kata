package org.ikigaidigital.interest;

import org.ikigaidigital.TimeDeposit;

/** Basic plan: 1% per year, no age limits beyond the common grace period. */
public final class BasicInterestPolicy implements InterestPolicy {

    private static final double ANNUAL_RATE = 0.01;

    @Override
    public String planType() {
        return "basic";
    }

    @Override
    public double monthlyInterest(TimeDeposit deposit) {
        return deposit.getBalance() * ANNUAL_RATE / MONTHS_PER_YEAR;
    }
}
