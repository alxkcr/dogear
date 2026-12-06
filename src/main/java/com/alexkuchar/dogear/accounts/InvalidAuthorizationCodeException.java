package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class InvalidAuthorizationCodeException extends ErrorResponseException {

    InvalidAuthorizationCodeException() {
        super(HttpStatus.UNAUTHORIZED, AccountProblems.of(HttpStatus.UNAUTHORIZED, "invalid-authorization-code",
                "Invalid authorization code", "The identity provider rejected the authorization code."), null);
    }
}
