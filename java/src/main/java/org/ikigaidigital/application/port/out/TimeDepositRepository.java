package org.ikigaidigital.application.port.out;

import org.ikigaidigital.TimeDeposit;

import java.util.List;

public interface TimeDepositRepository {

    /** All deposits ordered by id. */
    List<TimeDeposit> findAll();

    /** Persists the current balance of each given deposit. */
    void saveBalances(List<TimeDeposit> deposits);
}
