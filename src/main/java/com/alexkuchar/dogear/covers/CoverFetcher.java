package com.alexkuchar.dogear.covers;

import com.alexkuchar.dogear.catalog.CatalogBooks.BookCoverId;
import org.springframework.stereotype.Component;

@Component
class CoverFetcher {

    private final CoversApi coversApi;
    private final CoverStorage storage;
    private final CoverRecords records;

    CoverFetcher(CoversApi coversApi, CoverStorage storage, CoverRecords records) {
        this.coversApi = coversApi;
        this.storage = storage;
        this.records = records;
    }

    void fetch(BookCoverId book) {
        if (book.coverId() == null || records.statusOf(book.bookId()).isPresent()) {
            return;
        }
        long coverId = book.coverId();
        if (storage.contains(coverId)) {
            records.record(book.bookId(), coverId, CoverStatus.STORED);
            return;
        }
        var images = coversApi.fetch(coverId);
        images.ifPresent(found -> storage.store(coverId, found));
        records.record(book.bookId(), coverId, images.isPresent() ? CoverStatus.STORED : CoverStatus.MISSING);
    }
}
