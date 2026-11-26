package org.ikigaidigital.interest;

import org.ikigaidigital.TimeDeposit;

/** Premium plan: 5% per year, starting after day 45. */
public final class PremiumInterestPolicy implements InterestPolicy {

    private static final double ANNUAL_RATE = 0.05;
    private static final int LAST_DAY_WITHOUT_INTEREST = 45;

    @Override
    public String planType() {
        return "premium";
    }

    @Override
    public double monthlyInterest(TimeDeposit deposit) {
        if (deposit.getDays() <= LAST_DAY_WITHOUT_INTEREST) {
            return 0;
        }
        return deposit.getBalance() * ANNUAL_RATE / MONTHS_PER_YEAR;
    }
}
