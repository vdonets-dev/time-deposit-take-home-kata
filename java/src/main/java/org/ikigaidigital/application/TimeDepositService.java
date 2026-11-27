package org.ikigaidigital.application;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.application.port.in.GetAllTimeDepositsUseCase;
import org.ikigaidigital.application.port.in.UpdateAllBalancesUseCase;
import org.ikigaidigital.application.port.out.TimeDepositRepository;
import org.ikigaidigital.application.port.out.WithdrawalRepository;
import org.ikigaidigital.domain.Withdrawal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Implements both use cases on top of the outbound ports and the domain calculator. */
@Slf4j
@Service
@RequiredArgsConstructor
public class TimeDepositService implements GetAllTimeDepositsUseCase, UpdateAllBalancesUseCase {

  private static final int BEFORE_FIRST_ID = Integer.MIN_VALUE;

  private final TimeDepositRepository timeDeposits;
  private final WithdrawalRepository withdrawals;
  private final TimeDepositCalculator calculator;
  private final BalanceUpdateProperties properties;

  /**
   * One transaction, so a failure leaves every balance untouched. Deposits are read in id-ordered
   * batches, so memory stays bounded however many deposits there are. Every row is locked as it is
   * read, and always in id order, so a concurrent run waits instead of overwriting this run's
   * balances, and the two cannot deadlock.
   */
  @Override
  @Transactional
  public void updateAllBalances() {
    int depositsUpdated = 0;
    List<TimeDeposit> batch = lockNextBatchAfter(BEFORE_FIRST_ID);
    while (!batch.isEmpty()) {
      applyMonthlyInterest(batch);
      depositsUpdated += batch.size();
      batch = lockNextBatchAfter(batch.getLast().getId());
    }
    log.info("Applied monthly interest to {} time deposits", depositsUpdated);
  }

  @Override
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public List<TimeDepositWithWithdrawals> getAllTimeDeposits() {
    return attachWithdrawals(timeDeposits.findAll());
  }

  @Override
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public List<TimeDepositWithWithdrawals> getTimeDeposits(PageRequest pageRequest) {
    return attachWithdrawals(timeDeposits.findPage(pageRequest.offset(), pageRequest.size()));
  }

  private List<TimeDeposit> lockNextBatchAfter(int afterId) {
    return timeDeposits.lockBatchAfter(afterId, properties.batchSize());
  }

  private void applyMonthlyInterest(List<TimeDeposit> batch) {
    calculator.updateBalance(batch);
    timeDeposits.saveBalances(batch);
  }

  /** REPEATABLE READ on the callers makes both queries see the same snapshot. */
  private List<TimeDepositWithWithdrawals> attachWithdrawals(List<TimeDeposit> deposits) {
    if (deposits.isEmpty()) {
      return List.of();
    }
    Map<Integer, List<Withdrawal>> withdrawalsByDepositId = findWithdrawalsByDepositId(deposits);
    return deposits.stream()
        .map(
            deposit ->
                new TimeDepositWithWithdrawals(
                    deposit, withdrawalsByDepositId.getOrDefault(deposit.getId(), List.of())))
        .toList();
  }

  /**
   * The deposits are ordered by id with no gaps from other rows, so their withdrawals are exactly
   * those with a deposit id between the first and the last one: one range query on an indexed
   * column instead of one query per deposit or an unbounded IN list.
   */
  private Map<Integer, List<Withdrawal>> findWithdrawalsByDepositId(List<TimeDeposit> deposits) {
    return withdrawals
        .findByTimeDepositIdBetween(deposits.getFirst().getId(), deposits.getLast().getId())
        .stream()
        .collect(Collectors.groupingBy(Withdrawal::timeDepositId));
  }
}
