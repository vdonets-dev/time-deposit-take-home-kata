package org.ikigaidigital.application;

import java.util.List;
import org.ikigaidigital.domain.StoredTimeDeposit;
import org.ikigaidigital.domain.Withdrawal;

/** A stored deposit and its withdrawal history, returned together by the listing use case. */
public record TimeDepositWithWithdrawals(StoredTimeDeposit deposit, List<Withdrawal> withdrawals) {}
