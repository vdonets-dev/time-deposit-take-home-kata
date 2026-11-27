package org.ikigaidigital.application.port.out;

import java.util.List;
import org.ikigaidigital.TimeDeposit;

/** Outbound port: storage of time deposits. */
public interface TimeDepositRepository {

  /** Returns all deposits ordered by id. */
  List<TimeDeposit> findAll();

  /** Returns one page of deposits ordered by id. */
  List<TimeDeposit> findPage(long offset, int limit);

  /** Returns the next deposits after {@code afterId} by id, locked until the transaction ends. */
  List<TimeDeposit> lockBatchAfter(int afterId, int limit);

  /** Saves only the balances; the other fields never change. */
  void saveBalances(List<TimeDeposit> deposits);
}
