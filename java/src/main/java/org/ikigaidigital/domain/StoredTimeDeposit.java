package org.ikigaidigital.domain;

import java.math.BigDecimal;
import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;

/** A persisted deposit whose principal retains every cent in the SQL decimal column. */
public record StoredTimeDeposit(int id, String planType, BigDecimal balance, int days) {

  /** Credits the monthly interest to the original decimal balance. */
  public StoredTimeDeposit accrueInterest(TimeDepositCalculator calculator) {
    // Only the interest calculation uses the shared calculator's double-based input.
    TimeDeposit deposit = new TimeDeposit(id, planType, balance.doubleValue(), days);
    BigDecimal interest = calculator.monthlyInterest(deposit);
    return new StoredTimeDeposit(id, planType, balance.add(interest), days);
  }
}
