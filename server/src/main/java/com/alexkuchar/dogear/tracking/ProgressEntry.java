package com.alexkuchar.dogear.tracking;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "progress_entries")
class ProgressEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private UUID sessionId;

    private int page;

    private Instant recordedAt;

    protected ProgressEntry() {
    }

    ProgressEntry(UUID sessionId, int page, Instant now) {
        this.sessionId = sessionId;
        this.page = page;
        this.recordedAt = now;
    }

    UUID sessionId() {
        return sessionId;
    }

    int page() {
        return page;
    }

    Instant recordedAt() {
        return recordedAt;
    }
}
