package com.alexkuchar.dogear.reviews;

import com.alexkuchar.dogear.accounts.UserDeleted;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class DeletedUserReviews {

    private final ReviewRepository reviews;
    private final ReviewReportRepository reports;
    private final ApplicationEventPublisher events;

    DeletedUserReviews(ReviewRepository reviews, ReviewReportRepository reports, ApplicationEventPublisher events) {
        this.reviews = reviews;
        this.reports = reports;
        this.events = events;
    }

    @ApplicationModuleListener
    void on(UserDeleted event) {
        reports.deleteByReporterId(event.userId());
        for (var review : reviews.findByUserId(event.userId())) {
            reports.deleteByReviewId(review.id());
            reviews.delete(review);
            events.publishEvent(new ReviewDeleted(review.id(), review.bookId(), event.userId()));
        }
    }
}
