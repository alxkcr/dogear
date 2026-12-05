package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class RegistrationConflictException extends ErrorResponseException {

    RegistrationConflictException() {
        super(HttpStatus.CONFLICT, AccountProblems.of(HttpStatus.CONFLICT, "registration-conflict",
                "Registration conflict", "Registration could not be completed with the submitted details."), null);
    }
}
