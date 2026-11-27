package org.ikigaidigital.adapter.in.web;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.ikigaidigital.adapter.in.web.api.TimeDepositsApi;
import org.ikigaidigital.adapter.in.web.api.model.TimeDepositDto;
import org.ikigaidigital.application.PageRequest;
import org.ikigaidigital.application.TimeDepositWithWithdrawals;
import org.ikigaidigital.application.port.in.GetAllTimeDepositsUseCase;
import org.ikigaidigital.application.port.in.UpdateAllBalancesUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/** Implements the interface generated from src/main/resources/static/openapi.yaml. */
@RestController
@RequiredArgsConstructor
class TimeDepositController implements TimeDepositsApi {

  private final GetAllTimeDepositsUseCase getAllTimeDeposits;
  private final UpdateAllBalancesUseCase updateAllBalances;

  @Override
  public ResponseEntity<List<TimeDepositDto>> getAllTimeDeposits(Integer page, Integer size) {
    return ResponseEntity.ok(
        findDeposits(page, size).stream().map(TimeDepositDtoMapper::toTimeDepositDto).toList());
  }

  @Override
  public ResponseEntity<Void> updateAllBalances() {
    updateAllBalances.updateAllBalances();
    return ResponseEntity.noContent().build();
  }

  /** Without {@code size} the whole list is returned, as the requirements ask; paging is opt-in. */
  private List<TimeDepositWithWithdrawals> findDeposits(Integer page, Integer size) {
    if (size == null) {
      return getAllTimeDeposits.getAllTimeDeposits();
    }
    return getAllTimeDeposits.getTimeDeposits(new PageRequest(page, size));
  }
}
