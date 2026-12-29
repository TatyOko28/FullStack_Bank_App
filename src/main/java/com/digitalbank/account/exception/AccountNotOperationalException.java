package com.digitalbank.account.exception;

import com.digitalbank.common.exception.BusinessRuleException;

public class AccountNotOperationalException extends BusinessRuleException {

    public AccountNotOperationalException(String message) {
        super("ACCOUNT_NOT_OPERATIONAL", message);
    }
}
