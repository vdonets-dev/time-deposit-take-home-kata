package org.ikigaidigital.application;

import java.util.List;
import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.domain.Withdrawal;

/**
 * Read model for listing deposits. TimeDeposit itself is a shared class that must not change, so
 * its withdrawals are attached here instead of being added as a field.
 */
public record TimeDepositWithWithdrawals(TimeDeposit deposit, List<Withdrawal> withdrawals) {}
