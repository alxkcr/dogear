package com.alexkuchar.dogear.reviews;

import com.alexkuchar.dogear.accounts.UserAccounts;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class ReviewModeration {

    private final ReviewRepository reviews;
    private final ReviewReportRepository reports;
    private final UserAccounts userAccounts;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    ReviewModeration(ReviewRepository reviews, ReviewReportRepository reports, UserAccounts userAccounts,
            ApplicationEventPublisher events, Clock clock) {
        this.reviews = reviews;
        this.reports = reports;
        this.userAccounts = userAccounts;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    void report(UUID reporterId, UUID reviewId, String reason) {
        if (!userAccounts.emailVerified(reporterId)) {
            throw ReviewProblems.emailNotVerifiedToReport();
        }
        var review = lock(reviewId);
        if (review.userId().equals(reporterId)) {
            throw ReviewProblems.ownReview();
        }
        if (reports.insertUnlessReported(UUID.randomUUID(), reviewId, reporterId, reason, now()) == 0) {
            throw ReviewProblems.alreadyReported();
        }
        if (review.hideIfReportedBy(reports.countByReviewId(reviewId))) {
            events.publishEvent(new ReviewHidden(reviewId, review.bookId()));
        }
    }

    @Transactional(readOnly = true)
    Page<Queued> queue(Pageable pageable) {
        var page = reviews.findReportedOrHidden(pageable);
        var reviewIds = page.getContent().stream().map(Review::id).toList();
        var reportsByReview = reports.findByReviewIdInOrderByCreatedAtAsc(reviewIds).stream()
                .collect(Collectors.groupingBy(ReviewReport::reviewId));
        var names = userAccounts.displayNames(page.getContent().stream().map(Review::userId).toList());
        var queued = page.getContent().stream()
                .map(review -> new Queued(new Reviews.Authored(review, names.get(review.userId())),
                        reportsByReview.getOrDefault(review.id(), List.of())))
                .toList();
        return new PageImpl<>(queued, page.getPageable(), page.getTotalElements());
    }

    @Transactional
    void remove(UUID reviewId) {
        var review = lock(reviewId);
        reviews.delete(review);
        events.publishEvent(new ReviewDeleted(reviewId, review.bookId(), review.userId()));
    }

    @Transactional
    void restore(UUID reviewId) {
        var review = lock(reviewId);
        reports.deleteByReviewId(reviewId);
        if (review.restore()) {
            events.publishEvent(new ReviewRestored(reviewId, review.bookId()));
        }
    }

    private Review lock(UUID reviewId) {
        return reviews.findByIdForUpdate(reviewId).orElseThrow(ReviewProblems::noSuchReview);
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    record Queued(Reviews.Authored authored, List<ReviewReport> reports) {
    }
}
