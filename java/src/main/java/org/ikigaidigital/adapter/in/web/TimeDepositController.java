package org.ikigaidigital.adapter.in.web;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.Withdrawal;
import org.ikigaidigital.adapter.in.web.api.TimeDepositsApi;
import org.ikigaidigital.adapter.in.web.api.model.TimeDepositDto;
import org.ikigaidigital.adapter.in.web.api.model.WithdrawalDto;
import org.ikigaidigital.application.TimeDepositWithWithdrawals;
import org.ikigaidigital.application.port.in.GetAllTimeDepositsUseCase;
import org.ikigaidigital.application.port.in.UpdateAllBalancesUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Implements the interface generated from src/main/resources/static/openapi.yaml. */
@RestController
class TimeDepositController implements TimeDepositsApi {

    private final GetAllTimeDepositsUseCase getAllTimeDeposits;
    private final UpdateAllBalancesUseCase updateAllBalances;

    TimeDepositController(GetAllTimeDepositsUseCase getAllTimeDeposits, UpdateAllBalancesUseCase updateAllBalances) {
        this.getAllTimeDeposits = getAllTimeDeposits;
        this.updateAllBalances = updateAllBalances;
    }

    @Override
    public ResponseEntity<List<TimeDepositDto>> getAllTimeDeposits() {
        return ResponseEntity.ok(getAllTimeDeposits.getAllTimeDeposits().stream()
                .map(TimeDepositController::toDto)
                .toList());
    }

    @Override
    public ResponseEntity<Void> updateAllBalances() {
        updateAllBalances.updateAllBalances();
        return ResponseEntity.noContent().build();
    }

    private static TimeDepositDto toDto(TimeDepositWithWithdrawals item) {
        TimeDeposit deposit = item.deposit();
        return new TimeDepositDto()
                .id(deposit.getId())
                .planType(deposit.getPlanType())
                .balance(BigDecimal.valueOf(deposit.getBalance()).setScale(2, RoundingMode.HALF_UP))
                .days(deposit.getDays())
                .withdrawals(item.withdrawals().stream().map(TimeDepositController::toDto).toList());
    }

    private static WithdrawalDto toDto(Withdrawal withdrawal) {
        return new WithdrawalDto()
                .id(withdrawal.id())
                .amount(withdrawal.amount())
                .date(withdrawal.date());
    }
}
