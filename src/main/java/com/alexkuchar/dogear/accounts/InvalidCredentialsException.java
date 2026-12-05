package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class InvalidCredentialsException extends ErrorResponseException {

    InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, AccountProblems.of(HttpStatus.UNAUTHORIZED, "invalid-credentials",
                "Invalid credentials", "Email or password is incorrect."), null);
    }
}
