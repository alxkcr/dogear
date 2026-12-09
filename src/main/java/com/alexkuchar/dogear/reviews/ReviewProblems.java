package com.alexkuchar.dogear.reviews;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

final class ReviewProblems {

    private static final String TYPE_BASE = "https://dogear.alexkuchar.com/problems/";

    private ReviewProblems() {
    }

    static ErrorResponseException bookNotFound() {
        return of(HttpStatus.NOT_FOUND, "book-not-found", "Book not found", "No book with this ID.");
    }

    static ErrorResponseException emailNotVerified() {
        return of(HttpStatus.FORBIDDEN, "email-not-verified", "Email not verified",
                "Verify your email address before writing reviews.");
    }

    static ErrorResponseException bookNotStarted() {
        return of(HttpStatus.CONFLICT, "book-not-started", "Book not started",
                "Only books on your shelf as READING, READ or DID_NOT_FINISH can be reviewed.");
    }

    static ErrorResponseException alreadyReviewed() {
        return of(HttpStatus.CONFLICT, "review-already-exists", "Review already exists",
                "You have already reviewed this book. Update your review instead.");
    }

    static ErrorResponseException reviewNotFound() {
        return of(HttpStatus.NOT_FOUND, "review-not-found", "Review not found",
                "You have not reviewed this book.");
    }

    static ErrorResponseException profileNotFound() {
        return of(HttpStatus.NOT_FOUND, "profile-not-found", "Profile not found",
                "No public profile with this ID.");
    }

    static ErrorResponseException noSuchReview() {
        return of(HttpStatus.NOT_FOUND, "review-not-found", "Review not found", "No review with this ID.");
    }

    static ErrorResponseException emailNotVerifiedToReport() {
        return of(HttpStatus.FORBIDDEN, "email-not-verified", "Email not verified",
                "Verify your email address before reporting reviews.");
    }

    static ErrorResponseException ownReview() {
        return of(HttpStatus.CONFLICT, "own-review", "Own review", "You cannot report your own review.");
    }

    static ErrorResponseException alreadyReported() {
        return of(HttpStatus.CONFLICT, "review-already-reported", "Review already reported",
                "You have already reported this review.");
    }

    private static ErrorResponseException of(HttpStatus status, String type, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(TYPE_BASE + type));
        problem.setTitle(title);
        return new ErrorResponseException(status, problem, null);
    }
}
