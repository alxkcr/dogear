package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class UnverifiedProviderEmailException extends ErrorResponseException {

    UnverifiedProviderEmailException() {
        super(HttpStatus.FORBIDDEN, AccountProblems.of(HttpStatus.FORBIDDEN, "unverified-provider-email",
                "Unverified email address",
                "The identity provider has not verified this account's email address."), null);
    }
}
