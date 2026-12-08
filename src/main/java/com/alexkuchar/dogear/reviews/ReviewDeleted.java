package com.alexkuchar.dogear.reviews;

import java.util.UUID;

public record ReviewDeleted(UUID reviewId, UUID bookId, UUID userId) {
}
