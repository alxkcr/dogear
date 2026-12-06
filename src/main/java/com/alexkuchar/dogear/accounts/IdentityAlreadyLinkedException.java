package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class IdentityAlreadyLinkedException extends ErrorResponseException {

    IdentityAlreadyLinkedException() {
        super(HttpStatus.CONFLICT, AccountProblems.of(HttpStatus.CONFLICT, "identity-already-linked", "Identity already linked",
                "This identity is already linked to another account."), null);
    }
}
