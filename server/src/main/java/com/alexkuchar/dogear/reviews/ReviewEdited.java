package com.alexkuchar.dogear.reviews;

import java.util.UUID;

public record ReviewEdited(UUID reviewId, UUID bookId, UUID userId, int rating) {
}
