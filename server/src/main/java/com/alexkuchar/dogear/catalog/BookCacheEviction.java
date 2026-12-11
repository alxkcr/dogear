package com.alexkuchar.dogear.catalog;

import java.util.Objects;
import java.util.UUID;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class BookCacheEviction {

    private final CacheManager caches;

    BookCacheEviction(CacheManager caches) {
        this.caches = caches;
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
    }

    private Cache cache(String name) {
        return Objects.requireNonNull(caches.getCache(name), name);
    }
}
