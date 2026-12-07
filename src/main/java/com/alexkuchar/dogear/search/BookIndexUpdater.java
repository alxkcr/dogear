package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.catalog.BookPersisted;
import com.alexkuchar.dogear.catalog.BookUpdated;
import com.alexkuchar.dogear.catalog.CatalogBooks;
import java.io.IOException;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class BookIndexUpdater {

    private final CatalogBooks catalogBooks;
    private final BookIndex bookIndex;
    private final JdbcClient jdbc;

    BookIndexUpdater(CatalogBooks catalogBooks, BookIndex bookIndex, JdbcClient jdbc) {
        this.catalogBooks = catalogBooks;
        this.bookIndex = bookIndex;
        this.jdbc = jdbc;
    }

    @ApplicationModuleListener
    void on(BookPersisted event) throws IOException {
        index(event.bookId());
    }

    @ApplicationModuleListener
    void on(BookUpdated event) throws IOException {
        index(event.bookId());
    }

    private void index(UUID bookId) throws IOException {
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended('search:' || CAST(:bookId AS text), 0))")
                .param("bookId", bookId)
                .query()
                .singleValue();
        var book = catalogBooks.byId(bookId);
        if (book.isPresent()) {
            bookIndex.put(BookDocument.of(book.get()));
        }
    }
}
