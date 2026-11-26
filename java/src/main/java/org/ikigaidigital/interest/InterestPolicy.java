package org.ikigaidigital.interest;

import org.ikigaidigital.TimeDeposit;

/**
 * Interest rule for one plan type. Adding a plan means adding an implementation
 * and registering it with the calculator; existing policies stay untouched.
 */
public interface InterestPolicy {

    int MONTHS_PER_YEAR = 12;

    /** Plan type this policy applies to, matched exactly against {@link TimeDeposit#getPlanType()}. */
    String planType();

    /** Unrounded interest for one month. Rounding is the caller's responsibility. */
    double monthlyInterest(TimeDeposit deposit);
}
