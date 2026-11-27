package org.ikigaidigital.application.port.in;

/** Inbound port: monthly interest for every deposit. */
public interface UpdateAllBalancesUseCase {

  /**
   * Applies one month of interest to every stored deposit and saves the new balances, all or
   * nothing. Concurrent calls run one after the other, so each applies a full month.
   */
  void updateAllBalances();
}
