package com.digitalbank.ledger.enums;

public enum LedgerAccountType {
    ASSET, LIABILITY, EQUITY, INCOME, EXPENSE;

    /** Actifs et charges augmentent au débit ; passifs, capitaux propres et produits au crédit. */
    public boolean isDebitNormal() {
        return this == ASSET || this == EXPENSE;
    }
}
