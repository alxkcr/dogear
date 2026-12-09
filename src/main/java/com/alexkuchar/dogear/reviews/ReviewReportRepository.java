package com.alexkuchar.dogear.reviews;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface ReviewReportRepository extends JpaRepository<ReviewReport, UUID> {

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO review_reports (id, review_id, reporter_id, reason, created_at)
            VALUES (:id, :reviewId, :reporterId, :reason, :now)
            ON CONFLICT (review_id, reporter_id) DO NOTHING
            """)
    int insertUnlessReported(UUID id, UUID reviewId, UUID reporterId, String reason, Instant now);

    long countByReviewId(UUID reviewId);

    List<ReviewReport> findByReviewIdInOrderByCreatedAtAsc(Collection<UUID> reviewIds);

    @Modifying
    @Query("DELETE FROM ReviewReport report WHERE report.reviewId = :reviewId")
    int deleteByReviewId(UUID reviewId);

    @Modifying
    @Query("DELETE FROM ReviewReport report WHERE report.reporterId = :reporterId")
    int deleteByReporterId(UUID reporterId);
}
