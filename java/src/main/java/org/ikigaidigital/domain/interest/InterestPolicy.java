package org.ikigaidigital.domain.interest;

import org.ikigaidigital.TimeDeposit;

/**
 * Interest rule for one plan type, including when the plan starts and stops earning (for example
 * the 30-day grace period). Each plan is its own implementation, so changing one plan never touches
 * another; a new plan is a new implementation registered in {@link StandardInterestPolicies}.
 */
public interface InterestPolicy {

  /**
   * Plan type this policy applies to, matched exactly against {@link TimeDeposit#getPlanType()}.
   */
  String planType();

  /** Unrounded, so rounding happens once, in the calculator, as in the original. */
  double calculateMonthlyInterest(TimeDeposit deposit);
}
