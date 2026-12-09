package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class InvalidIdTokenException extends ErrorResponseException {

    InvalidIdTokenException() {
        super(HttpStatus.UNAUTHORIZED, AccountProblems.of(HttpStatus.UNAUTHORIZED, "invalid-id-token",
                "Invalid ID token", "The identity provider's ID token could not be verified."), null);
    }
}
