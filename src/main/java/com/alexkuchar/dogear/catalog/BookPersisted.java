package com.alexkuchar.dogear.catalog;

import java.util.UUID;

public record BookPersisted(UUID bookId, String openLibraryKey) {
}
