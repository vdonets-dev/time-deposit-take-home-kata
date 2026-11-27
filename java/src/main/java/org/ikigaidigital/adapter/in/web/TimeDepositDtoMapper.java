package org.ikigaidigital.adapter.in.web;

import java.util.List;
import org.ikigaidigital.adapter.in.web.api.model.TimeDepositDto;
import org.ikigaidigital.adapter.in.web.api.model.WithdrawalDto;
import org.ikigaidigital.application.TimeDepositWithWithdrawals;
import org.ikigaidigital.domain.StoredTimeDeposit;
import org.ikigaidigital.domain.Withdrawal;

/** Maps the application read model to the DTOs generated from the OpenAPI contract. */
final class TimeDepositDtoMapper {

  private TimeDepositDtoMapper() {}

  static TimeDepositDto toTimeDepositDto(TimeDepositWithWithdrawals depositWithWithdrawals) {
    StoredTimeDeposit deposit = depositWithWithdrawals.deposit();
    return new TimeDepositDto()
        .id(deposit.id())
        .planType(deposit.planType())
        .balance(deposit.balance())
        .days(deposit.days())
        .withdrawals(toWithdrawalDtos(depositWithWithdrawals.withdrawals()));
  }

  private static List<WithdrawalDto> toWithdrawalDtos(List<Withdrawal> withdrawals) {
    return withdrawals.stream().map(TimeDepositDtoMapper::toWithdrawalDto).toList();
  }

  private static WithdrawalDto toWithdrawalDto(Withdrawal withdrawal) {
    return new WithdrawalDto()
        .id(withdrawal.id())
        .amount(withdrawal.amount())
        .date(withdrawal.date());
  }
}
