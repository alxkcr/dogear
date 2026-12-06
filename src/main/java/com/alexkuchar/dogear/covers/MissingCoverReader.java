package com.alexkuchar.dogear.covers;

import com.alexkuchar.dogear.catalog.CatalogBooks;
import com.alexkuchar.dogear.catalog.CatalogBooks.BookCoverId;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.UUID;
import org.springframework.batch.infrastructure.item.ItemReader;

class MissingCoverReader implements ItemReader<BookCoverId> {

    private final CatalogBooks catalogBooks;
    private final CoverRecords records;
    private final int pageSize;
    private final long limit;
    private final Queue<BookCoverId> buffer = new ArrayDeque<>();
    private UUID lastId;
    private boolean exhausted;
    private long read;

    MissingCoverReader(CatalogBooks catalogBooks, CoverRecords records, int pageSize, long limit) {
        this.catalogBooks = catalogBooks;
        this.records = records;
        this.pageSize = pageSize;
        this.limit = limit;
    }

    @Override
    public BookCoverId read() {
        if (read >= limit) {
            return null;
        }
        while (buffer.isEmpty() && !exhausted) {
            var page = catalogBooks.coverIds(lastId, pageSize);
            exhausted = page.size() < pageSize;
            if (!page.isEmpty()) {
                lastId = page.getLast().bookId();
                var recorded = records.recorded(page.stream().map(BookCoverId::bookId).toList());
                page.stream().filter(book -> !recorded.contains(book.bookId())).forEach(buffer::add);
            }
        }
        var next = buffer.poll();
        if (next != null) {
            read++;
        }
        return next;
    }
}
