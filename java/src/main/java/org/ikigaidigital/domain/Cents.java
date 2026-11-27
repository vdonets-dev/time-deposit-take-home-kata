package org.ikigaidigital.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Conversion of the double balances held by TimeDeposit into exact amounts in cents. */
public final class Cents {

  public static final int SCALE = 2;

  private Cents() {}

  /**
   * BigDecimal.valueOf uses the shortest decimal form of the double, so 10008.33 stays 10008.33,
   * and binary noise from double addition (0.30000000000000004) is rounded away.
   */
  public static BigDecimal of(double amount) {
    return BigDecimal.valueOf(amount).setScale(SCALE, RoundingMode.HALF_UP);
  }
}
