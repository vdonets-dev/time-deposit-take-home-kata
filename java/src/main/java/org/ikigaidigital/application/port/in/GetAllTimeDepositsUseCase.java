package org.ikigaidigital.application.port.in;

import org.ikigaidigital.application.TimeDepositWithWithdrawals;

import java.util.List;

public interface GetAllTimeDepositsUseCase {

    /** All deposits ordered by id, each with its withdrawals ordered by date. */
    List<TimeDepositWithWithdrawals> getAllTimeDeposits();
}
