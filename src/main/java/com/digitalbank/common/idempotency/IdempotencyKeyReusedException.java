package com.digitalbank.common.idempotency;

import com.digitalbank.common.exception.BusinessRuleException;

public class IdempotencyKeyReusedException extends BusinessRuleException {

    public IdempotencyKeyReusedException() {
        super("IDEMPOTENCY_KEY_REUSED", "Cette Idempotency-Key a déjà servi pour une requête différente");
    }
}
