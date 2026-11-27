package org.ikigaidigital.domain;

import java.math.BigDecimal;
import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;

@SuppressWarnings({"checkstyle:MissingJavadocType", "checkstyle:MissingJavadocMethod"})
public record StoredTimeDeposit(int id, String planType, BigDecimal balance, int days) {

  public StoredTimeDeposit accrueInterest(TimeDepositCalculator calculator) {
    TimeDeposit deposit = new TimeDeposit(id, planType, balance.doubleValue(), days);
    return new StoredTimeDeposit(
        id, planType, balance.add(calculator.monthlyInterest(deposit)), days);
  }
}
