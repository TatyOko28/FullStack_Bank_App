package com.digitalbank.ledger.dto;

import java.math.BigDecimal;

import com.digitalbank.ledger.entity.LedgerAccount;
import com.digitalbank.ledger.enums.EntryDirection;

/** Une ligne d'écriture à passer. */
public record Posting(LedgerAccount account, EntryDirection direction, BigDecimal amount) {

    public static Posting debit(LedgerAccount account, BigDecimal amount) {
        return new Posting(account, EntryDirection.DEBIT, amount);
    }

    public static Posting credit(LedgerAccount account, BigDecimal amount) {
        return new Posting(account, EntryDirection.CREDIT, amount);
    }
}
