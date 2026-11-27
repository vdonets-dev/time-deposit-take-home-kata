package org.ikigaidigital.application.port.out;

import java.util.List;
import org.ikigaidigital.domain.Withdrawal;

/** Outbound port: storage of withdrawals. */
public interface WithdrawalRepository {

  /** Returns withdrawals of deposits with an id in [firstId, lastId], by date, then id. */
  List<Withdrawal> findByTimeDepositIdBetween(int firstId, int lastId);
}
