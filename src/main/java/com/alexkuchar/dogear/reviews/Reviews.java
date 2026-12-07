package com.alexkuchar.dogear.reviews;

import com.alexkuchar.dogear.accounts.UserAccounts;
import com.alexkuchar.dogear.catalog.CatalogBooks;
import com.alexkuchar.dogear.tracking.StartedBooks;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class Reviews {

    static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));

    private final ReviewRepository reviews;
    private final CatalogBooks catalogBooks;
    private final UserAccounts userAccounts;
    private final StartedBooks startedBooks;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    Reviews(ReviewRepository reviews, CatalogBooks catalogBooks, UserAccounts userAccounts,
            StartedBooks startedBooks, ApplicationEventPublisher events, Clock clock) {
        this.reviews = reviews;
        this.catalogBooks = catalogBooks;
        this.userAccounts = userAccounts;
        this.startedBooks = startedBooks;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    Authored post(UUID userId, UUID bookId, Review.Content content) {
        requireReviewable(userId, bookId);
        if (reviews.insertUnlessReviewed(UUID.randomUUID(), userId, bookId, content.rating(), content.text(),
                content.spoiler(), now()) == 0) {
            throw ReviewProblems.alreadyReviewed();
        }
        var review = own(userId, bookId);
        events.publishEvent(new ReviewPosted(review.id(), bookId, userId, review.rating()));
        return withReviewer(review);
    }

    @Transactional(readOnly = true)
    Authored get(UUID userId, UUID bookId) {
        return withReviewer(own(userId, bookId));
    }

    @Transactional
    Authored update(UUID userId, UUID bookId, Review.Content content) {
        var review = own(userId, bookId);
        requireReviewable(userId, bookId);
        review.edit(content, now());
        events.publishEvent(new ReviewEdited(review.id(), bookId, userId, review.rating()));
        return withReviewer(review);
    }

    @Transactional
    void delete(UUID userId, UUID bookId) {
        var review = own(userId, bookId);
        if (reviews.deleteByUserIdAndBookId(userId, bookId) == 0) {
            throw ReviewProblems.reviewNotFound();
        }
        events.publishEvent(new ReviewDeleted(review.id(), bookId, userId));
    }

    @Transactional(readOnly = true)
    Page<Authored> ofBook(UUID bookId, Pageable pageable) {
        requireBook(bookId);
        var page = reviews.findByBookIdAndHiddenFalse(bookId, pageable);
        return new PageImpl<>(withReviewers(page.getContent()), page.getPageable(), page.getTotalElements());
    }

    private void requireReviewable(UUID userId, UUID bookId) {
        requireBook(bookId);
        if (!userAccounts.emailVerified(userId)) {
            throw ReviewProblems.emailNotVerified();
        }
        if (!startedBooks.hasStarted(userId, bookId)) {
            throw ReviewProblems.bookNotStarted();
        }
    }

    private void requireBook(UUID bookId) {
        if (catalogBooks.byId(bookId).isEmpty()) {
            throw ReviewProblems.bookNotFound();
        }
    }

    private Review own(UUID userId, UUID bookId) {
        return reviews.findByUserIdAndBookId(userId, bookId).orElseThrow(ReviewProblems::reviewNotFound);
    }

    private Authored withReviewer(Review review) {
        return withReviewers(List.of(review)).getFirst();
    }

    private List<Authored> withReviewers(List<Review> page) {
        var names = userAccounts.displayNames(page.stream().map(Review::userId).toList());
        return page.stream().map(review -> new Authored(review, names.get(review.userId()))).toList();
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    record Authored(Review review, String reviewerName) {
    }
}
