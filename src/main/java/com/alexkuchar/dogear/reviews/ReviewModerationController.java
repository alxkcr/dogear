package com.alexkuchar.dogear.reviews;

import com.alexkuchar.dogear.reviews.ReviewController.Reviewer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReviewModerationController {

    static final int MAX_REASON_LENGTH = 1_000;

    private final ReviewModeration moderation;

    ReviewModerationController(ReviewModeration moderation) {
        this.moderation = moderation;
    }

    @PostMapping("/api/v1/reviews/{reviewId}/reports")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void report(@PathVariable UUID reviewId, @Valid @RequestBody ReportRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        moderation.report(UUID.fromString(jwt.getSubject()), reviewId, request.reason().strip());
    }

    @GetMapping("/api/v1/admin/reviews/reported")
    PagedModel<QueuedReviewResponse> queue(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(moderation.queue(PageRequest.of(page, size)).map(QueuedReviewResponse::of));
    }

    @DeleteMapping("/api/v1/admin/reviews/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable UUID reviewId) {
        moderation.remove(reviewId);
    }

    @PostMapping("/api/v1/admin/reviews/{reviewId}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void restore(@PathVariable UUID reviewId) {
        moderation.restore(reviewId);
    }

    record ReportRequest(@NotBlank @Size(max = MAX_REASON_LENGTH) String reason) {
    }

    record QueuedReviewResponse(UUID id, UUID bookId, Reviewer reviewer, int rating, String text, boolean spoiler,
            Instant createdAt, Instant updatedAt, boolean hidden, int reportCount, List<ReportResponse> reports) {

        static QueuedReviewResponse of(ReviewModeration.Queued queued) {
            var review = queued.authored().review();
            var reports = queued.reports().stream()
                    .map(report -> new ReportResponse(report.reason(), report.createdAt()))
                    .toList();
            return new QueuedReviewResponse(review.id(), review.bookId(),
                    new Reviewer(queued.authored().reviewerName()), review.rating(), review.text(),
                    review.spoiler(), review.createdAt(), review.updatedAt(), review.hidden(), reports.size(),
                    reports);
        }
    }

    record ReportResponse(String reason, Instant reportedAt) {
    }
}
