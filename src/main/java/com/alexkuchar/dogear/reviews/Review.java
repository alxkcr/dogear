package com.alexkuchar.dogear.reviews;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reviews")
class Review {

    @Id
    private UUID id;

    private UUID userId;

    private UUID bookId;

    private int rating;

    private String text;

    private boolean spoiler;

    private boolean hidden;

    private Instant createdAt;

    private Instant updatedAt;

    protected Review() {
    }

    UUID id() {
        return id;
    }

    UUID userId() {
        return userId;
    }

    UUID bookId() {
        return bookId;
    }

    int rating() {
        return rating;
    }

    String text() {
        return text;
    }

    boolean spoiler() {
        return spoiler;
    }

    Instant createdAt() {
        return createdAt;
    }

    Instant updatedAt() {
        return updatedAt;
    }

    void edit(Content content, Instant now) {
        this.rating = content.rating();
        this.text = content.text();
        this.spoiler = content.spoiler();
        this.updatedAt = now;
    }

    record Content(int rating, String text, boolean spoiler) {
    }
}
