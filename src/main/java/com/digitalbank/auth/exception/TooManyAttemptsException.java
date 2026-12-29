package com.digitalbank.auth.exception;

import org.springframework.http.HttpStatus;

import com.digitalbank.common.exception.BusinessException;

public class TooManyAttemptsException extends BusinessException {

    public TooManyAttemptsException() {
        super(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS", "Trop de tentatives, patientez une minute");
    }
}
