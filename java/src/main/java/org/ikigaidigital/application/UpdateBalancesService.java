package org.ikigaidigital.application;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.application.port.in.UpdateAllBalancesUseCase;
import org.ikigaidigital.application.port.out.TimeDepositRepository;
import org.ikigaidigital.domain.StoredTimeDeposit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Applies monthly interest to stored deposits. */
@Slf4j
@Service
@RequiredArgsConstructor
public class UpdateBalancesService implements UpdateAllBalancesUseCase {

  private static final long BEFORE_FIRST_ID = (long) Integer.MIN_VALUE - 1;

  private final TimeDepositRepository timeDeposits;
  private final TimeDepositCalculator calculator;
  private final BalanceUpdateProperties properties;

  @Override
  @Transactional
  public void updateAllBalances() {
    long depositsUpdated = 0;
    List<StoredTimeDeposit> batch = lockNextBatchAfter(BEFORE_FIRST_ID);
    while (!batch.isEmpty()) {
      applyMonthlyInterest(batch);
      depositsUpdated += batch.size();
      batch = lockNextBatchAfter(batch.getLast().id());
    }
    log.info("Applied monthly interest to {} time deposits", depositsUpdated);
  }

  private List<StoredTimeDeposit> lockNextBatchAfter(long afterId) {
    return timeDeposits.lockBatchAfter(afterId, properties.batchSize());
  }

  private void applyMonthlyInterest(List<StoredTimeDeposit> batch) {
    // The brief states updateBalance is correct, so every balance change goes through it.
    List<TimeDeposit> deposits = batch.stream().map(StoredTimeDeposit::toTimeDeposit).toList();
    calculator.updateBalance(deposits);
    timeDeposits.saveBalances(deposits.stream().map(StoredTimeDeposit::fromTimeDeposit).toList());
  }
}
