package com.alexkuchar.dogear.reviews;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReviewController {

    static final int MAX_TEXT_LENGTH = 10_000;

    private final Reviews reviews;

    ReviewController(Reviews reviews) {
        this.reviews = reviews;
    }

    @PostMapping("/api/v1/books/{bookId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    ReviewResponse post(@PathVariable UUID bookId, @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ReviewResponse.of(reviews.post(userId(jwt), bookId, request.content()));
    }

    @GetMapping("/api/v1/books/{bookId}/reviews")
    PagedModel<ReviewResponse> ofBook(
            @PathVariable UUID bookId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var pageable = PageRequest.of(page, size, Reviews.NEWEST_FIRST);
        return new PagedModel<>(reviews.ofBook(bookId, pageable).map(ReviewResponse::of));
    }

    @GetMapping("/api/v1/me/reviews/{bookId}")
    ReviewResponse own(@PathVariable UUID bookId, @AuthenticationPrincipal Jwt jwt) {
        return ReviewResponse.of(reviews.get(userId(jwt), bookId));
    }

    @PutMapping("/api/v1/me/reviews/{bookId}")
    ReviewResponse update(@PathVariable UUID bookId, @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ReviewResponse.of(reviews.update(userId(jwt), bookId, request.content()));
    }

    @DeleteMapping("/api/v1/me/reviews/{bookId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID bookId, @AuthenticationPrincipal Jwt jwt) {
        reviews.delete(userId(jwt), bookId);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    record ReviewRequest(
            @NotNull @Min(1) @Max(5) Integer rating,
            @Size(max = MAX_TEXT_LENGTH) String text,
            boolean spoiler) {

        Review.Content content() {
            var trimmed = text == null ? null : text.strip();
            return new Review.Content(rating, trimmed == null || trimmed.isEmpty() ? null : trimmed, spoiler);
        }
    }

    record ReviewResponse(UUID id, UUID bookId, Reviewer reviewer, int rating, String text, boolean spoiler,
            Instant createdAt, Instant updatedAt) {

        static ReviewResponse of(Reviews.Authored authored) {
            var review = authored.review();
            return new ReviewResponse(review.id(), review.bookId(), new Reviewer(authored.reviewerName()),
                    review.rating(), review.text(), review.spoiler(), review.createdAt(), review.updatedAt());
        }
    }

    record Reviewer(String displayName) {
    }
}
