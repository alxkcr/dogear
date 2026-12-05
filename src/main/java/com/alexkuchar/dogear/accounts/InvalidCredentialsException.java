package com.alexkuchar.dogear.accounts;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

class InvalidCredentialsException extends ErrorResponseException {

    InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, problem(), null);
    }

    private static ProblemDetail problem() {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        problem.setType(URI.create("https://dogear.alexkuchar.com/problems/invalid-credentials"));
        problem.setTitle("Invalid credentials");
        return problem;
    }
}
