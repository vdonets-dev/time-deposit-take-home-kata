package org.ikigaidigital.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings of the balance-update run, from {@code time-deposits.balance-update}. */
@ConfigurationProperties("time-deposits.balance-update")
public record BalanceUpdateProperties(int batchSize) {

  private static final int MIN_BATCH_SIZE = 1;

  /** Fails startup on a batch size below 1, which would silently update nothing. */
  public BalanceUpdateProperties {
    if (batchSize < MIN_BATCH_SIZE) {
      throw new IllegalArgumentException(
          "batch-size must be at least " + MIN_BATCH_SIZE + ", was " + batchSize);
    }
  }
}
