package org.ikigaidigital.application;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.ikigaidigital.application.port.in.GetAllTimeDepositsUseCase;
import org.ikigaidigital.application.port.out.TimeDepositRepository;
import org.ikigaidigital.application.port.out.WithdrawalRepository;
import org.ikigaidigital.domain.StoredTimeDeposit;
import org.ikigaidigital.domain.Withdrawal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@SuppressWarnings("checkstyle:MissingJavadocType")
public class GetTimeDepositsService implements GetAllTimeDepositsUseCase {

  private final TimeDepositRepository timeDeposits;
  private final WithdrawalRepository withdrawals;

  @Override
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public List<TimeDepositWithWithdrawals> getAllTimeDeposits() {
    return attachWithdrawals(timeDeposits.findAll());
  }

  private List<TimeDepositWithWithdrawals> attachWithdrawals(List<StoredTimeDeposit> deposits) {
    if (deposits.isEmpty()) {
      return List.of();
    }
    Map<Integer, List<Withdrawal>> withdrawalsByDepositId = findWithdrawalsByDepositId(deposits);
    return deposits.stream()
        .map(
            deposit ->
                new TimeDepositWithWithdrawals(
                    deposit, withdrawalsByDepositId.getOrDefault(deposit.id(), List.of())))
        .toList();
  }

  private Map<Integer, List<Withdrawal>> findWithdrawalsByDepositId(
      List<StoredTimeDeposit> deposits) {
    return withdrawals
        .findByTimeDepositIdBetween(deposits.getFirst().id(), deposits.getLast().id())
        .stream()
        .collect(Collectors.groupingBy(Withdrawal::timeDepositId));
  }
}
