package org.ikigaidigital.domain.interest;

import java.util.List;

/**
 * The plans XA Bank offers today. This is the one place a new plan is registered; the calculator
 * and the existing plans stay untouched.
 */
public final class StandardInterestPolicies {

  private static final List<InterestPolicy> ALL =
      List.of(new BasicInterestPolicy(), new StudentInterestPolicy(), new PremiumInterestPolicy());

  private StandardInterestPolicies() {}

  /** Returns basic, student and premium. */
  public static List<InterestPolicy> all() {
    return ALL;
  }
}
