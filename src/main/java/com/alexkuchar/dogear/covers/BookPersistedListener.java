package com.alexkuchar.dogear.covers;

import com.alexkuchar.dogear.catalog.BookPersisted;
import com.alexkuchar.dogear.catalog.CatalogBooks;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

@Component
class BookPersistedListener {

    private final CatalogBooks catalogBooks;
    private final CoverFetcher fetcher;

    BookPersistedListener(CatalogBooks catalogBooks, CoverFetcher fetcher) {
        this.catalogBooks = catalogBooks;
        this.fetcher = fetcher;
    }

    @ApplicationModuleListener(propagation = Propagation.NOT_SUPPORTED)
    void on(BookPersisted event) {
        catalogBooks.coverIdOf(event.bookId()).ifPresent(fetcher::fetch);
    }
}
