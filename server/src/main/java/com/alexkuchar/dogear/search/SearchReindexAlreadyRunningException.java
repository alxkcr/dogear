package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.shared.ProblemTypes;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

class SearchReindexAlreadyRunningException extends ErrorResponseException {

    SearchReindexAlreadyRunningException() {
        super(HttpStatus.CONFLICT, problem(), null);
    }

    private static ProblemDetail problem() {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "A search reindex is already running.");
        problem.setType(ProblemTypes.of("search-reindex-running"));
        problem.setTitle("Search reindex already running");
        return problem;
    }
}
