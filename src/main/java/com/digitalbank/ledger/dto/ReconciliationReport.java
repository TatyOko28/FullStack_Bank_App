package com.digitalbank.ledger.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReconciliationReport(Instant checkedAt, boolean consistent, List<Mismatch> mismatches,
                                   List<UUID> unbalancedEntries) {

    public record Mismatch(String iban, BigDecimal accountBalance, BigDecimal ledgerBalance) {
    }
}
