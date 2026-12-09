package com.alexkuchar.dogear.accounts;

import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class TooManyRequestsException extends ErrorResponseException {

    private final Duration retryAfter;

    TooManyRequestsException(Duration retryAfter) {
        super(HttpStatus.TOO_MANY_REQUESTS, AccountProblems.of(HttpStatus.TOO_MANY_REQUESTS, "too-many-requests",
                "Too many requests", "Too many attempts. Try again later."), null);
        this.retryAfter = retryAfter;
    }

    Duration retryAfter() {
        return retryAfter;
    }

    @Override
    public HttpHeaders getHeaders() {
        var headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, Long.toString(retryAfter.toSeconds()));
        return headers;
    }
}
