package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class InvalidRefreshTokenException extends ErrorResponseException {

    InvalidRefreshTokenException() {
        super(HttpStatus.UNAUTHORIZED, AccountProblems.of(HttpStatus.UNAUTHORIZED, "invalid-refresh-token",
                "Invalid refresh token", "The refresh token is invalid, expired or revoked. Log in again."), null);
    }
}
