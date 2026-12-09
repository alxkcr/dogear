package com.alexkuchar.dogear.accounts;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class InvalidAppleNotificationException extends ErrorResponseException {

    InvalidAppleNotificationException() {
        super(HttpStatus.BAD_REQUEST, AccountProblems.of(HttpStatus.BAD_REQUEST, "invalid-apple-notification",
                "Invalid Apple notification", "The notification payload could not be verified as signed by Apple."),
                null);
    }
}
