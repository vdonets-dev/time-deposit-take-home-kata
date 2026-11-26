package org.ikigaidigital.application;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.Withdrawal;

import java.util.List;

/**
 * Read model for listing deposits. TimeDeposit itself is a shared class that must not
 * change, so its withdrawals are attached here instead of being added as a field.
 */
public record TimeDepositWithWithdrawals(TimeDeposit deposit, List<Withdrawal> withdrawals) {
}
