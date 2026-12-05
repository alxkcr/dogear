package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class InvalidVerificationLinkException extends ErrorResponseException {

    InvalidVerificationLinkException() {
        super(HttpStatus.BAD_REQUEST, AccountProblems.of(HttpStatus.BAD_REQUEST, "invalid-verification-link",
                "Invalid verification link",
                "This verification link is invalid, already used or expired. Request a new verification email."),
                null);
    }
}
