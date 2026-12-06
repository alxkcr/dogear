package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class IdentityNotFoundException extends ErrorResponseException {

    IdentityNotFoundException() {
        super(HttpStatus.NOT_FOUND, AccountProblems.of(HttpStatus.NOT_FOUND, "identity-not-found", "Identity not found",
                "No identity with this ID is linked to the account."), null);
    }
}
