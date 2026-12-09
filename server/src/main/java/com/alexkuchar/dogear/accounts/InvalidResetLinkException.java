package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class InvalidResetLinkException extends ErrorResponseException {

    InvalidResetLinkException() {
        super(HttpStatus.BAD_REQUEST, AccountProblems.of(HttpStatus.BAD_REQUEST, "invalid-reset-link",
                "Invalid password reset link",
                "This password reset link is invalid, already used or expired. Request a new password reset email."),
                null);
    }
}
