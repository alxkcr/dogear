package com.alexkuchar.dogear.reviews;

import java.util.UUID;

public record ReviewPosted(UUID reviewId, UUID bookId, UUID userId, int rating) {
}
