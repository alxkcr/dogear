package com.alexkuchar.dogear.accounts;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

class WeakPasswordException extends ErrorResponseException {

    WeakPasswordException(String field, String reason) {
        super(HttpStatus.BAD_REQUEST, problem(field, reason), null);
    }

    static void rejectIfWeak(String field, String password, String email) {
        PasswordPolicy.violation(password, email).ifPresent(reason -> {
            throw new WeakPasswordException(field, reason);
        });
    }

    private static ProblemDetail problem(String field, String reason) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "The request contains invalid fields.");
        problem.setProperty("errors", List.of(Map.of("field", field, "message", reason)));
        return problem;
    }
}
