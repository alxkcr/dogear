package com.alexkuchar.dogear.catalog.openlibrary;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class OpenLibraryUnavailableException extends ErrorResponseException {

    OpenLibraryUnavailableException(Throwable cause) {
        super(HttpStatus.SERVICE_UNAVAILABLE, problem(), cause);
    }

    private static ProblemDetail problem() {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Open Library can't be reached right now. Try again later.");
        problem.setType(URI.create("https://dogear.alexkuchar.com/problems/open-library-unavailable"));
        problem.setTitle("Open Library unavailable");
        return problem;
    }
}
