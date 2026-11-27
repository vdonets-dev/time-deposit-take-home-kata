package org.ikigaidigital.application;

import java.util.List;
import java.util.TreeMap;
import org.ikigaidigital.application.port.out.TimeDepositRepository;
import org.ikigaidigital.domain.StoredTimeDeposit;

final class InMemoryTimeDeposits implements TimeDepositRepository {

  private final TreeMap<Integer, StoredTimeDeposit> rows = new TreeMap<>();

  void add(StoredTimeDeposit deposit) {
    rows.put(deposit.id(), deposit);
  }

  @Override
  public List<StoredTimeDeposit> findAll() {
    return List.copyOf(rows.values());
  }

  @Override
  public List<StoredTimeDeposit> lockBatchAfter(long afterId, int limit) {
    return rows.values().stream().filter(deposit -> deposit.id() > afterId).limit(limit).toList();
  }

  @Override
  public void saveBalances(List<StoredTimeDeposit> deposits) {
    deposits.forEach(this::add);
  }
}
