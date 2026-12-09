package com.alexkuchar.dogear.catalog.importing;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

class CatalogImportAlreadyRunningException extends ErrorResponseException {

    CatalogImportAlreadyRunningException() {
        super(HttpStatus.CONFLICT, problem(), null);
    }

    private static ProblemDetail problem() {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "A catalog import is already running.");
        problem.setType(URI.create("https://dogear.alexkuchar.com/problems/catalog-import-running"));
        problem.setTitle("Catalog import already running");
        return problem;
    }
}
