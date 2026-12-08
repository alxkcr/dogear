package com.alexkuchar.dogear.tracking;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "shelf_entries")
class ShelfEntry {

    @Id
    private UUID id;

    private UUID userId;

    private UUID bookId;

    @Enumerated(EnumType.STRING)
    private ShelfStatus status;

    private Instant createdAt;

    private Instant updatedAt;

    protected ShelfEntry() {
    }

    UUID id() {
        return id;
    }

    UUID bookId() {
        return bookId;
    }

    ShelfStatus status() {
        return status;
    }

    Instant createdAt() {
        return createdAt;
    }

    Instant updatedAt() {
        return updatedAt;
    }

    void changeStatus(ShelfStatus status, Instant now) {
        if (this.status != status) {
            this.status = status;
            this.updatedAt = now;
        }
    }
}
