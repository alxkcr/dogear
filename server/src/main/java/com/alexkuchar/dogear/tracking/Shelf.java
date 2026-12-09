package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.catalog.BookCovers;
import com.alexkuchar.dogear.catalog.BookCovers.Cover;
import com.alexkuchar.dogear.catalog.CatalogBooks;
import com.alexkuchar.dogear.catalog.CatalogBooks.CatalogBook;
import com.alexkuchar.dogear.tracking.ReadingSessions.PageCount;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class Shelf {

    static final Sort MOST_RECENTLY_UPDATED_FIRST = Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.asc("id"));

    private final ShelfEntryRepository entries;
    private final CatalogBooks catalogBooks;
    private final BookCovers bookCovers;
    private final ReadingSessions sessions;
    private final Clock clock;

    Shelf(ShelfEntryRepository entries, CatalogBooks catalogBooks, BookCovers bookCovers, ReadingSessions sessions,
            Clock clock) {
        this.entries = entries;
        this.catalogBooks = catalogBooks;
        this.bookCovers = bookCovers;
        this.sessions = sessions;
        this.clock = clock;
    }

    @Transactional
    Entry add(UUID userId, UUID bookId, ShelfStatus status, PageCount pageCount) {
        var book = catalogBooks.byId(bookId).orElseThrow(TrackingProblems::bookNotFound);
        var now = now();
        var entryId = UUID.randomUUID();
        if (entries.insertUnlessShelved(entryId, userId, bookId, status.name(), now) == 0) {
            throw TrackingProblems.alreadyShelved();
        }
        sessions.statusChanged(entryId, bookId, null, status, pageCount, now);
        return new Entry(book, bookCovers.byBookId(List.of(bookId)).get(bookId), status, now, now);
    }

    @Transactional(readOnly = true)
    Page<Entry> list(UUID userId, ShelfStatus status, Pageable pageable) {
        var page = status == null
                ? entries.findByUserId(userId, pageable)
                : entries.findByUserIdAndStatus(userId, status, pageable);
        return new PageImpl<>(withBooks(page.getContent()), page.getPageable(), page.getTotalElements());
    }

    @Transactional(readOnly = true)
    Entry get(UUID userId, UUID bookId) {
        return withBook(shelved(userId, bookId));
    }

    @Transactional
    Entry changeStatus(UUID userId, UUID bookId, ShelfStatus status, PageCount pageCount) {
        var entry = entries.lockByUserIdAndBookId(userId, bookId).orElseThrow(TrackingProblems::notShelved);
        var now = now();
        sessions.statusChanged(entry.id(), bookId, entry.status(), status, pageCount, now);
        entry.changeStatus(status, now);
        return withBook(entry);
    }

    @Transactional
    void remove(UUID userId, UUID bookId) {
        if (entries.deleteByUserIdAndBookId(userId, bookId) == 0) {
            throw TrackingProblems.notShelved();
        }
    }

    private ShelfEntry shelved(UUID userId, UUID bookId) {
        return entries.findByUserIdAndBookId(userId, bookId).orElseThrow(TrackingProblems::notShelved);
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    private Entry withBook(ShelfEntry entry) {
        return withBooks(List.of(entry)).getFirst();
    }

    private List<Entry> withBooks(List<ShelfEntry> shelved) {
        var bookIds = shelved.stream().map(ShelfEntry::bookId).toList();
        var books = catalogBooks.byIds(bookIds).stream()
                .collect(Collectors.toMap(CatalogBook::id, Function.identity()));
        var covers = bookCovers.byBookId(bookIds);
        return shelved.stream()
                .filter(entry -> books.containsKey(entry.bookId()))
                .map(entry -> new Entry(books.get(entry.bookId()), covers.get(entry.bookId()), entry.status(),
                        entry.createdAt(), entry.updatedAt()))
                .toList();
    }

    record Entry(CatalogBook book, Cover cover, ShelfStatus status, Instant addedAt, Instant updatedAt) {
    }
}
