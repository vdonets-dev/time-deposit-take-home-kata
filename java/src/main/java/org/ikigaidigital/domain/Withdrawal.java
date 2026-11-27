package org.ikigaidigital.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A withdrawal made from a time deposit. */
public record Withdrawal(int id, int timeDepositId, BigDecimal amount, LocalDate date) {}
