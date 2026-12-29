package com.digitalbank.account.exception;

import com.digitalbank.common.exception.BusinessRuleException;

public class InsufficientFundsException extends BusinessRuleException {

    public InsufficientFundsException() {
        super("INSUFFICIENT_FUNDS", "Solde disponible insuffisant");
    }
}
