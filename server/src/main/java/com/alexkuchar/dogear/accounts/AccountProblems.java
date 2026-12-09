package com.alexkuchar.dogear.accounts;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

final class AccountProblems {

    private static final String TYPE_BASE = "https://dogear.alexkuchar.com/problems/";

    private AccountProblems() {
    }

    static ProblemDetail of(HttpStatus status, String type, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(TYPE_BASE + type));
        problem.setTitle(title);
        return problem;
    }
}
