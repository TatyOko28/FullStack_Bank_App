package com.digitalbank.customer.exception;

import com.digitalbank.common.exception.BusinessRuleException;

public class KycNotVerifiedException extends BusinessRuleException {

    public KycNotVerifiedException() {
        super("KYC_NOT_VERIFIED", "Votre identité doit être vérifiée avant cette opération");
    }
}
