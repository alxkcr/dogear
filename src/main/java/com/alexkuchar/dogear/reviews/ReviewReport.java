package com.alexkuchar.dogear.reviews;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "review_reports")
class ReviewReport {

    @Id
    private UUID id;

    private UUID reviewId;

    private UUID reporterId;

    private String reason;

    private Instant createdAt;

    protected ReviewReport() {
    }

    UUID reviewId() {
        return reviewId;
    }

    String reason() {
        return reason;
    }

    Instant createdAt() {
        return createdAt;
    }
}
