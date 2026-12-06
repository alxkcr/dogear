package com.alexkuchar.dogear.search;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

class SearchReindexAlreadyRunningException extends ErrorResponseException {

    SearchReindexAlreadyRunningException() {
        super(HttpStatus.CONFLICT, problem(), null);
    }

    private static ProblemDetail problem() {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "A search reindex is already running.");
        problem.setType(URI.create("https://dogear.alexkuchar.com/problems/search-reindex-running"));
        problem.setTitle("Search reindex already running");
        return problem;
    }
}
