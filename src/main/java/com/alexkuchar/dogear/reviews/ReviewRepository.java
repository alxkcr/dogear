package com.alexkuchar.dogear.reviews;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface ReviewRepository extends JpaRepository<Review, UUID> {

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO reviews (id, user_id, book_id, rating, text, spoiler, created_at, updated_at)
            VALUES (:id, :userId, :bookId, :rating, :text, :spoiler, :now, :now)
            ON CONFLICT (user_id, book_id) DO NOTHING
            """)
    int insertUnlessReviewed(UUID id, UUID userId, UUID bookId, int rating, String text, boolean spoiler,
            Instant now);

    Optional<Review> findByUserIdAndBookId(UUID userId, UUID bookId);

    @Modifying
    @Query("DELETE FROM Review review WHERE review.userId = :userId AND review.bookId = :bookId")
    int deleteByUserIdAndBookId(UUID userId, UUID bookId);

    Page<Review> findByBookIdAndHiddenFalse(UUID bookId, Pageable pageable);

    List<Review> findByUserIdAndHiddenFalse(UUID userId, Sort sort);
}
