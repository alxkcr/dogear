package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class EmailNotVerifiedException extends ErrorResponseException {

    EmailNotVerifiedException(String detail) {
        super(HttpStatus.FORBIDDEN, AccountProblems.of(HttpStatus.FORBIDDEN, "email-not-verified",
                "Email not verified", detail), null);
    }
}
