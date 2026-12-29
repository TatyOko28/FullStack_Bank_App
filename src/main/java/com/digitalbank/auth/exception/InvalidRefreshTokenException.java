package com.digitalbank.auth.exception;

import org.springframework.http.HttpStatus;

import com.digitalbank.common.exception.BusinessException;

public class InvalidRefreshTokenException extends BusinessException {

    public InvalidRefreshTokenException() {
        super(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Session expirée, reconnectez-vous");
    }
}
