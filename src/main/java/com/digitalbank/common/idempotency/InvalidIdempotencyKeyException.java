package com.digitalbank.common.idempotency;

import org.springframework.http.HttpStatus;

import com.digitalbank.common.exception.BusinessException;

public class InvalidIdempotencyKeyException extends BusinessException {

    public InvalidIdempotencyKeyException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY",
                "Idempotency-Key doit contenir 8 à 100 caractères : lettres, chiffres, - ou _");
    }
}
