package com.digitalbank.loan.exception;

import com.digitalbank.common.exception.BusinessRuleException;

public class LoanNotEligibleException extends BusinessRuleException {

    public LoanNotEligibleException(String message) {
        super("LOAN_NOT_ELIGIBLE", message);
    }
}
