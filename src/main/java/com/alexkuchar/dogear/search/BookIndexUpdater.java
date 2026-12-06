package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.catalog.BookPersisted;
import com.alexkuchar.dogear.catalog.BookUpdated;
import com.alexkuchar.dogear.catalog.CatalogBooks;
import java.io.IOException;
import java.util.UUID;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class BookIndexUpdater {

    private final CatalogBooks catalogBooks;
    private final BookIndex bookIndex;

    BookIndexUpdater(CatalogBooks catalogBooks, BookIndex bookIndex) {
        this.catalogBooks = catalogBooks;
        this.bookIndex = bookIndex;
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
        var book = catalogBooks.byId(bookId);
        if (book.isPresent()) {
            bookIndex.put(BookDocument.of(book.get()));
        }
    }
}
