package com.alexkuchar.dogear.catalog;

import java.util.UUID;

public record BookUpdated(UUID bookId, String openLibraryKey) {
}
