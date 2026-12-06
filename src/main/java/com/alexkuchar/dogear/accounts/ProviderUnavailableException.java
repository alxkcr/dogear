package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class ProviderUnavailableException extends ErrorResponseException {

    ProviderUnavailableException() {
        super(HttpStatus.SERVICE_UNAVAILABLE, AccountProblems.of(HttpStatus.SERVICE_UNAVAILABLE,
                "provider-unavailable", "Identity provider unavailable",
                "Sign-in with this identity provider is not available right now."), null);
    }
}
