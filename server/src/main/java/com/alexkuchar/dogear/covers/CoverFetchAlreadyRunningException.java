package com.alexkuchar.dogear.covers;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

class CoverFetchAlreadyRunningException extends ErrorResponseException {

    CoverFetchAlreadyRunningException() {
        super(HttpStatus.CONFLICT, problem(), null);
    }

    private static ProblemDetail problem() {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "A cover fetch is already running.");
        problem.setType(URI.create("https://api.usedogear.com/problems/cover-fetch-running"));
        problem.setTitle("Cover fetch already running");
        return problem;
    }
}
