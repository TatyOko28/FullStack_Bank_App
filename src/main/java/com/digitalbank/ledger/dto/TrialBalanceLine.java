package com.digitalbank.ledger.dto;

import java.math.BigDecimal;

import com.digitalbank.ledger.enums.LedgerAccountType;

public record TrialBalanceLine(String code, String name, LedgerAccountType type, String currency, BigDecimal debit,
                               BigDecimal credit, BigDecimal balance) {
}
