package com.alexkuchar.dogear.tracking;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface ReadingSessionRepository extends JpaRepository<ReadingSession, UUID> {

    Page<ReadingSession> findByShelfEntryId(UUID shelfEntryId, Pageable pageable);

    Optional<ReadingSession> findByShelfEntryIdAndOutcome(UUID shelfEntryId, SessionOutcome outcome);

    Optional<ReadingSession> findByIdAndShelfEntryId(UUID id, UUID shelfEntryId);
}
