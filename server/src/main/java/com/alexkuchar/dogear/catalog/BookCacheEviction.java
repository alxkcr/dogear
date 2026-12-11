package com.alexkuchar.dogear.catalog;

import java.util.Objects;
import java.util.UUID;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class BookCacheEviction {

    private final CacheManager caches;
    private final JdbcClient jdbc;

    BookCacheEviction(CacheManager caches, JdbcClient jdbc) {
        this.caches = caches;
        this.jdbc = jdbc;
    }

    @TransactionalEventListener
    void on(BookUpdated event) {
        evict(event.bookId());
    }

    @TransactionalEventListener
    void on(BookPersisted event) {
        evict(event.bookId());
    }

    @TransactionalEventListener
    void on(CatalogImported event) {
        cache(CatalogCaches.BOOKS).clear();
        cache(CatalogCaches.ISBNS).clear();
    }

    private void evict(UUID bookId) {
        cache(CatalogCaches.BOOKS).evict(bookId);
        var isbns = cache(CatalogCaches.ISBNS);
        jdbc.sql("""
                        SELECT i.isbn_13 FROM edition_isbns i
                        JOIN editions e ON e.id = i.edition_id
                        WHERE e.book_id = :bookId""")
                .param("bookId", bookId)
                .query(String.class)
                .list()
                .forEach(isbns::evict);
    }

    private Cache cache(String name) {
        return Objects.requireNonNull(caches.getCache(name), name);
    }
}
