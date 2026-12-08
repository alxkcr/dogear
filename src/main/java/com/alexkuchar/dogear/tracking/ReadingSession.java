package com.alexkuchar.dogear.tracking;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reading_sessions")
class ReadingSession {

    @Id
    private UUID id;

    private UUID shelfEntryId;

    private UUID editionId;

    private int totalPages;

    @Enumerated(EnumType.STRING)
    private SessionOutcome outcome;

    private Instant startedAt;

    private Instant endedAt;

    protected ReadingSession() {
    }

    ReadingSession(UUID shelfEntryId, UUID editionId, int totalPages, Instant now) {
        this.id = UUID.randomUUID();
        this.shelfEntryId = shelfEntryId;
        this.editionId = editionId;
        this.totalPages = totalPages;
        this.outcome = SessionOutcome.IN_PROGRESS;
        this.startedAt = now;
    }

    UUID id() {
        return id;
    }

    UUID shelfEntryId() {
        return shelfEntryId;
    }

    UUID editionId() {
        return editionId;
    }

    int totalPages() {
        return totalPages;
    }

    SessionOutcome outcome() {
        return outcome;
    }

    Instant startedAt() {
        return startedAt;
    }

    Instant endedAt() {
        return endedAt;
    }

    void changePageCount(UUID editionId, int totalPages) {
        this.editionId = editionId;
        this.totalPages = totalPages;
    }

    void close(SessionOutcome outcome, Instant now) {
        this.outcome = outcome;
        this.endedAt = now;
    }
}
