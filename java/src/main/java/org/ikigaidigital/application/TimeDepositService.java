package org.ikigaidigital.application;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.Withdrawal;
import org.ikigaidigital.application.port.in.GetAllTimeDepositsUseCase;
import org.ikigaidigital.application.port.in.UpdateAllBalancesUseCase;
import org.ikigaidigital.application.port.out.TimeDepositRepository;
import org.ikigaidigital.application.port.out.WithdrawalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TimeDepositService implements GetAllTimeDepositsUseCase, UpdateAllBalancesUseCase {

    private final TimeDepositRepository timeDeposits;
    private final WithdrawalRepository withdrawals;
    private final TimeDepositCalculator calculator;

    public TimeDepositService(TimeDepositRepository timeDeposits,
                              WithdrawalRepository withdrawals,
                              TimeDepositCalculator calculator) {
        this.timeDeposits = timeDeposits;
        this.withdrawals = withdrawals;
        this.calculator = calculator;
    }

    @Override
    @Transactional
    public void updateAllBalances() {
        List<TimeDeposit> deposits = timeDeposits.findAll();
        calculator.updateBalance(deposits);
        timeDeposits.saveBalances(deposits);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimeDepositWithWithdrawals> getAllTimeDeposits() {
        // two queries in total instead of one withdrawal query per deposit
        Map<Integer, List<Withdrawal>> withdrawalsByDepositId = withdrawals.findAll().stream()
                .collect(Collectors.groupingBy(Withdrawal::timeDepositId));
        return timeDeposits.findAll().stream()
                .map(deposit -> new TimeDepositWithWithdrawals(
                        deposit, withdrawalsByDepositId.getOrDefault(deposit.getId(), List.of())))
                .toList();
    }
}
