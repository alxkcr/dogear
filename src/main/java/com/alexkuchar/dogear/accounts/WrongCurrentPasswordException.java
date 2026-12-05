package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class WrongCurrentPasswordException extends ErrorResponseException {

    WrongCurrentPasswordException() {
        super(HttpStatus.BAD_REQUEST, AccountProblems.of(HttpStatus.BAD_REQUEST, "wrong-current-password",
                "Wrong current password", "The current password is not correct."), null);
    }
}
