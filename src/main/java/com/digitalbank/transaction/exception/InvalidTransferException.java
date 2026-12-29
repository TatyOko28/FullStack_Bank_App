package com.digitalbank.transaction.exception;

import com.digitalbank.common.exception.BusinessRuleException;

public class InvalidTransferException extends BusinessRuleException {

    public InvalidTransferException(String code, String message) {
        super(code, message);
    }
}
