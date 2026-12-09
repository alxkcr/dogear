package com.alexkuchar.dogear.reviews;

import com.alexkuchar.dogear.catalog.BookRatings;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class BookRatingUpdater {

    private final JdbcClient jdbc;
    private final BookRatings bookRatings;

    BookRatingUpdater(JdbcClient jdbc, BookRatings bookRatings) {
        this.jdbc = jdbc;
        this.bookRatings = bookRatings;
    }

    @ApplicationModuleListener
    void on(ReviewPosted event) {
        recompute(event.bookId());
    }

    @ApplicationModuleListener
    void on(ReviewEdited event) {
        recompute(event.bookId());
    }

    @ApplicationModuleListener
    void on(ReviewDeleted event) {
        recompute(event.bookId());
    }

    @ApplicationModuleListener
    void on(ReviewHidden event) {
        recompute(event.bookId());
    }

    @ApplicationModuleListener
    void on(ReviewRestored event) {
        recompute(event.bookId());
    }

    private void recompute(UUID bookId) {
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(CAST(:bookId AS text), 0))")
                .param("bookId", bookId)
                .query()
                .singleValue();
        var rating = jdbc.sql("""
                SELECT ROUND(AVG(rating), 2) AS average_rating, COUNT(*) AS review_count
                FROM reviews
                WHERE book_id = :bookId AND NOT hidden
                """)
                .param("bookId", bookId)
                .query((rs, row) -> new Rating(rs.getBigDecimal("average_rating"), rs.getInt("review_count")))
                .single();
        bookRatings.update(bookId, rating.average(), rating.count());
    }

    private record Rating(BigDecimal average, int count) {
    }
}
