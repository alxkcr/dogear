package com.alexkuchar.dogear.catalog;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BookRatings {

    private final JdbcClient jdbc;
    private final ApplicationEventPublisher events;

    BookRatings(JdbcClient jdbc, ApplicationEventPublisher events) {
        this.jdbc = jdbc;
        this.events = events;
    }

    @Transactional
    public void update(UUID bookId, BigDecimal averageRating, int reviewCount) {
        jdbc.sql("""
                UPDATE books SET average_rating = :averageRating, review_count = :reviewCount
                WHERE id = :id
                  AND (average_rating IS DISTINCT FROM :averageRating OR review_count <> :reviewCount)
                RETURNING open_library_key
                """)
                .param("id", bookId)
                .param("averageRating", averageRating)
                .param("reviewCount", reviewCount)
                .query(String.class)
                .optional()
                .ifPresent(key -> events.publishEvent(new BookUpdated(bookId, key)));
    }
}
