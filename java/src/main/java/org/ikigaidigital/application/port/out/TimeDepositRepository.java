package org.ikigaidigital.application.port.out;

import java.util.List;
import org.ikigaidigital.domain.StoredTimeDeposit;

/** Outbound port: storage of time deposits. */
public interface TimeDepositRepository {

  /** Returns all deposits ordered by id. */
  List<StoredTimeDeposit> findAll();

  /** Returns one page of deposits ordered by id. */
  List<StoredTimeDeposit> findPage(long offset, int limit);

  /** Returns the next deposits after {@code afterId} by id, locked until the transaction ends. */
  List<StoredTimeDeposit> lockBatchAfter(long afterId, int limit);

  /** Saves only the balances; the other fields never change. */
  void saveBalances(List<StoredTimeDeposit> deposits);
}
