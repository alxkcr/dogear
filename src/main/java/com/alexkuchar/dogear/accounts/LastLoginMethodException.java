package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class LastLoginMethodException extends ErrorResponseException {

    LastLoginMethodException() {
        super(HttpStatus.CONFLICT, AccountProblems.of(HttpStatus.CONFLICT, "last-login-method", "Last way to sign in",
                "This identity is the only way to sign in to the account, so it cannot be unlinked."), null);
    }
}
