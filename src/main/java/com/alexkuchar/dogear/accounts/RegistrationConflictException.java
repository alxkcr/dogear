package com.alexkuchar.dogear.accounts;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

class RegistrationConflictException extends ErrorResponseException {

    RegistrationConflictException() {
        super(HttpStatus.CONFLICT, problem(), null);
    }

    private static ProblemDetail problem() {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Registration could not be completed with the submitted details.");
        problem.setType(URI.create("https://dogear.alexkuchar.com/problems/registration-conflict"));
        problem.setTitle("Registration conflict");
        return problem;
    }
}
