package com.alexkuchar.dogear.tracking;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ReadingSessionRepository extends JpaRepository<ReadingSession, UUID> {

    Page<ReadingSession> findByShelfEntryId(UUID shelfEntryId, Pageable pageable);

    Optional<ReadingSession> findByShelfEntryIdAndOutcome(UUID shelfEntryId, SessionOutcome outcome);

    Optional<ReadingSession> findByIdAndShelfEntryId(UUID id, UUID shelfEntryId);

    @Query("""
            SELECT session FROM ReadingSession session
            WHERE session.outcome = com.alexkuchar.dogear.tracking.SessionOutcome.IN_PROGRESS
            AND session.shelfEntryId IN (SELECT entry.id FROM ShelfEntry entry WHERE entry.userId = :userId)
            """)
    List<ReadingSession> openOf(UUID userId);
}
