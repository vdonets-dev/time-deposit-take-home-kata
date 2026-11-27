package org.ikigaidigital.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.ikigaidigital.TimeDeposit;

/** A deposit with its exact stored balance. */
public record StoredTimeDeposit(int id, String planType, BigDecimal balance, int days) {

  private static final int CENT_SCALE = 2;

  /**
   * Reads back a deposit updated by {@code TimeDepositCalculator.updateBalance}. Its balance is a
   * {@code double}, so it is rounded to cents; this is exact while a {@code double} still resolves
   * a cent, below about 70 trillion.
   */
  public static StoredTimeDeposit fromTimeDeposit(TimeDeposit deposit) {
    return new StoredTimeDeposit(
        deposit.getId(),
        deposit.getPlanType(),
        BigDecimal.valueOf(deposit.getBalance()).setScale(CENT_SCALE, RoundingMode.HALF_UP),
        deposit.getDays());
  }

  /** The shared type the original calculator works on. */
  public TimeDeposit toTimeDeposit() {
    return new TimeDeposit(id, planType, balance.doubleValue(), days);
  }
}
