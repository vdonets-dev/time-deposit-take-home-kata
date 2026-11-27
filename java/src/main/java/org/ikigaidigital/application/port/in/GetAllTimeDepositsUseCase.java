package org.ikigaidigital.application.port.in;

import java.util.List;
import org.ikigaidigital.application.TimeDepositWithWithdrawals;

/** Inbound port: reading deposits together with their withdrawals. */
public interface GetAllTimeDepositsUseCase {

  /** Returns all deposits ordered by id, each with its withdrawals ordered by date. */
  List<TimeDepositWithWithdrawals> getAllTimeDeposits();
}
