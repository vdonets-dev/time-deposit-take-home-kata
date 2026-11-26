package org.ikigaidigital.application;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.Withdrawal;
import org.ikigaidigital.application.port.out.TimeDepositRepository;
import org.ikigaidigital.application.port.out.WithdrawalRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Uses in-memory fakes for the outbound ports, so it checks outcomes, not interactions. */
class TimeDepositServiceTest {

    private final InMemoryTimeDeposits timeDeposits = new InMemoryTimeDeposits();
    private final List<Withdrawal> withdrawals = new ArrayList<>();
    private final WithdrawalRepository withdrawalRepository = () -> withdrawals;

    private final TimeDepositService service =
            new TimeDepositService(timeDeposits, withdrawalRepository, new TimeDepositCalculator());

    @Test
    void updateAllBalancesPersistsOneMonthOfInterestForEveryDeposit() {
        timeDeposits.add(new TimeDeposit(1, "basic", 10_000.00, 60));
        timeDeposits.add(new TimeDeposit(2, "premium", 10_000.00, 10));

        service.updateAllBalances();

        assertThat(timeDeposits.storedBalance(1)).isEqualTo(10_008.33);
        assertThat(timeDeposits.storedBalance(2)).isEqualTo(10_000.00);
    }

    @Test
    void getAllTimeDepositsAttachesEachDepositsOwnWithdrawals() {
        timeDeposits.add(new TimeDeposit(1, "basic", 10_000.00, 60));
        timeDeposits.add(new TimeDeposit(2, "student", 5_000.00, 90));
        Withdrawal first = new Withdrawal(10, 1, new BigDecimal("100.00"), LocalDate.of(2026, 10, 1));
        Withdrawal second = new Withdrawal(11, 1, new BigDecimal("50.00"), LocalDate.of(2026, 11, 1));
        withdrawals.addAll(List.of(first, second));

        List<TimeDepositWithWithdrawals> result = service.getAllTimeDeposits();

        assertThat(result).extracting(item -> item.deposit().getId()).containsExactly(1, 2);
        assertThat(result.getFirst().withdrawals()).containsExactly(first, second);
        assertThat(result.getLast().withdrawals()).isEmpty();
    }

    /** Stores copies, like a database would, so the test only sees what was explicitly saved. */
    private static final class InMemoryTimeDeposits implements TimeDepositRepository {

        private final Map<Integer, TimeDeposit> rows = new HashMap<>();

        void add(TimeDeposit deposit) {
            rows.put(deposit.getId(), copy(deposit));
        }

        double storedBalance(int id) {
            return rows.get(id).getBalance();
        }

        @Override
        public List<TimeDeposit> findAll() {
            return rows.values().stream()
                    .sorted(Comparator.comparingInt(TimeDeposit::getId))
                    .map(InMemoryTimeDeposits::copy)
                    .toList();
        }

        @Override
        public void saveBalances(List<TimeDeposit> deposits) {
            deposits.forEach(deposit -> rows.get(deposit.getId()).setBalance(deposit.getBalance()));
        }

        private static TimeDeposit copy(TimeDeposit d) {
            return new TimeDeposit(d.getId(), d.getPlanType(), d.getBalance(), d.getDays());
        }
    }
}
