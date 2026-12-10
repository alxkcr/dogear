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

    static ErrorResponseException editionNotFound() {
        return of(HttpStatus.NOT_FOUND, "edition-not-found", "Edition not found",
                "No edition of this book with this ID.");
    }

    static ErrorResponseException totalPagesRequired() {
        return of(HttpStatus.UNPROCESSABLE_CONTENT, "total-pages-required", "Total pages required",
                "The session needs a total page count. Choose an edition with a page count or enter totalPages.");
    }

    static ErrorResponseException pageBeyondTotal() {
        return of(HttpStatus.UNPROCESSABLE_CONTENT, "page-beyond-total", "Page beyond total",
                "The current page must be between 0 and the session's total pages.");
    }

    static ErrorResponseException noOpenSession() {
        return of(HttpStatus.CONFLICT, "no-open-session", "No open reading session",
                "You are not reading this book. Move it to READING to start a session.");
    }

    static ErrorResponseException sessionNotFound() {
        return of(HttpStatus.NOT_FOUND, "reading-session-not-found", "Reading session not found",
                "This book has no reading session with this ID on your shelf.");
    }

    private static ErrorResponseException of(HttpStatus status, String type, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(TYPE_BASE + type));
        problem.setTitle(title);
        return new ErrorResponseException(status, problem, null);
    }
}
