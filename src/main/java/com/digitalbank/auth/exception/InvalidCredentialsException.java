package com.digitalbank.auth.exception;

import org.springframework.http.HttpStatus;

import com.digitalbank.common.exception.BusinessException;

/** Message volontairement identique que l'e-mail soit inconnu, le mot de passe faux ou le compte bloqué. */
public class InvalidCredentialsException extends BusinessException {

    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Identifiants invalides ou compte temporairement bloqué");
    }
}
