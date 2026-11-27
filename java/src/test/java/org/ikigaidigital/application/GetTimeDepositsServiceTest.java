package org.ikigaidigital.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.ikigaidigital.application.port.out.WithdrawalRepository;
import org.ikigaidigital.domain.StoredTimeDeposit;
import org.ikigaidigital.domain.Withdrawal;
import org.junit.jupiter.api.Test;

class GetTimeDepositsServiceTest {

  private final InMemoryTimeDeposits timeDeposits = new InMemoryTimeDeposits();

  @Test
  void getAllTimeDeposits_depositsWithWithdrawals_attachesEachDepositsOwn() {
    timeDeposits.add(new StoredTimeDeposit(1, "basic", new BigDecimal("10000.00"), 60));
    timeDeposits.add(new StoredTimeDeposit(2, "basic", new BigDecimal("10000.00"), 60));
    Withdrawal first = new Withdrawal(10, 1, new BigDecimal("100.00"), LocalDate.of(2026, 10, 1));
    Withdrawal second = new Withdrawal(11, 1, new BigDecimal("100.00"), LocalDate.of(2026, 10, 1));
    List<Withdrawal> withdrawals = List.of(first, second);
    WithdrawalRepository repository =
        (firstId, lastId) ->
            withdrawals.stream()
                .filter(
                    withdrawal ->
                        withdrawal.timeDepositId() >= firstId
                            && withdrawal.timeDepositId() <= lastId)
                .toList();
    GetTimeDepositsService service = new GetTimeDepositsService(timeDeposits, repository);

    List<TimeDepositWithWithdrawals> result = service.getAllTimeDeposits();

    assertThat(result).extracting(item -> item.deposit().id()).containsExactly(1, 2);
    assertThat(result.getFirst().withdrawals()).containsExactly(first, second);
    assertThat(result.getLast().withdrawals()).isEmpty();
  }
}
