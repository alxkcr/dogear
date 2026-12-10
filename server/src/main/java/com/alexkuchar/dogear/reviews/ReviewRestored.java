package com.alexkuchar.dogear.reviews;

import java.util.UUID;

public record ReviewRestored(UUID reviewId, UUID bookId) {
}
