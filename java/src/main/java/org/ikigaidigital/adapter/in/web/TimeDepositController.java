package org.ikigaidigital.adapter.in.web;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.ikigaidigital.adapter.in.web.api.TimeDepositsApi;
import org.ikigaidigital.adapter.in.web.api.model.TimeDepositDto;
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
  public ResponseEntity<List<TimeDepositDto>> getAllTimeDeposits() {
    return ResponseEntity.ok(
        getAllTimeDeposits.getAllTimeDeposits().stream()
            .map(TimeDepositDtoMapper::toTimeDepositDto)
            .toList());
  }

  @Override
  public ResponseEntity<Void> updateAllBalances() {
    updateAllBalances.updateAllBalances();
    return ResponseEntity.noContent().build();
  }
}
