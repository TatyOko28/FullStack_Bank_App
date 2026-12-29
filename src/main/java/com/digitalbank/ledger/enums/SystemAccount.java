package com.digitalbank.ledger.enums;

import com.digitalbank.common.enums.Currency;

/** Comptes internes de la banque ; un compte par devise est créé par la migration V5. */
public enum SystemAccount {
    CASH, LOANS_RECEIVABLE, CARD_SETTLEMENT, INTEREST_INCOME;

    public String code(Currency currency) {
        return name() + "-" + currency;
    }
}
