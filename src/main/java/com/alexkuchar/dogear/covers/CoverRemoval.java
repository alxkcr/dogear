package com.alexkuchar.dogear.covers;

import com.alexkuchar.dogear.catalog.CatalogBooks;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class CoverRemoval {

    private final CatalogBooks catalogBooks;
    private final CoverRecords records;
    private final CoverStorage storage;

    CoverRemoval(CatalogBooks catalogBooks, CoverRecords records, CoverStorage storage) {
        this.catalogBooks = catalogBooks;
        this.records = records;
        this.storage = storage;
    }

    void remove(UUID bookId) {
        var book = catalogBooks.coverIdOf(bookId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No book with this ID."));
        var coverIds = new HashSet<>(records.storedCoverIds(Set.of(bookId)).values());
        if (book.coverId() != null) {
            coverIds.add(book.coverId());
        }
        records.record(bookId, book.coverId(), CoverStatus.REMOVED);
        coverIds.forEach(storage::delete);
    }
}
