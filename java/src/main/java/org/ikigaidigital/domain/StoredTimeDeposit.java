package org.ikigaidigital.domain;

import java.math.BigDecimal;
import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;

/** A deposit with its exact stored balance. */
public record StoredTimeDeposit(int id, String planType, BigDecimal balance, int days) {

  /** Adds the rounded interest to the stored balance. */
  public StoredTimeDeposit accrueInterest(TimeDepositCalculator calculator) {
    TimeDeposit deposit = new TimeDeposit(id, planType, balance.doubleValue(), days);
    return new StoredTimeDeposit(
        id, planType, balance.add(calculator.calculateMonthlyInterest(deposit)), days);
  }
}
