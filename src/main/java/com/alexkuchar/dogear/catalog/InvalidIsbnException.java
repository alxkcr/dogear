package com.alexkuchar.dogear.catalog;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

class InvalidIsbnException extends ErrorResponseException {

    InvalidIsbnException() {
        super(HttpStatus.BAD_REQUEST, problem(), null);
    }

    private static ProblemDetail problem() {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Not a valid ISBN-10 or ISBN-13. Check the length and the check digit.");
        problem.setType(URI.create("https://dogear.alexkuchar.com/problems/invalid-isbn"));
        problem.setTitle("Invalid ISBN");
        return problem;
    }
}
