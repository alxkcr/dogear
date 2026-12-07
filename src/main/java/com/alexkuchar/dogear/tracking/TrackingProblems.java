package com.alexkuchar.dogear.tracking;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

final class TrackingProblems {

    private static final String TYPE_BASE = "https://dogear.alexkuchar.com/problems/";

    private TrackingProblems() {
    }

    static ErrorResponseException bookNotFound() {
        return of(HttpStatus.NOT_FOUND, "book-not-found", "Book not found", "No book with this ID.");
    }

    static ErrorResponseException alreadyShelved() {
        return of(HttpStatus.CONFLICT, "book-already-shelved", "Book already on shelf",
                "This book is already on your shelf. Change its status instead.");
    }

    static ErrorResponseException notShelved() {
        return of(HttpStatus.NOT_FOUND, "shelf-entry-not-found", "Shelf entry not found",
                "This book is not on your shelf.");
    }

    private static ErrorResponseException of(HttpStatus status, String type, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(TYPE_BASE + type));
        problem.setTitle(title);
        return new ErrorResponseException(status, problem, null);
    }
}
