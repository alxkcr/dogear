package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.catalog.BookCovers;
import com.alexkuchar.dogear.catalog.BookCovers.Cover;
import com.alexkuchar.dogear.catalog.CatalogBooks;
import com.alexkuchar.dogear.catalog.CatalogBooks.CatalogBook;
import com.alexkuchar.dogear.tracking.ReadingSessions.Session;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class CurrentlyReading {

    static final Comparator<Reading> MOST_RECENT_ACTIVITY_FIRST = Comparator
            .comparing(Reading::lastActivityAt).reversed()
            .thenComparing(reading -> reading.session().id());

    private final ShelfEntryRepository entries;
    private final ReadingSessionRepository sessions;
    private final ProgressEntryRepository progress;
    private final CatalogBooks catalogBooks;
    private final BookCovers bookCovers;

    CurrentlyReading(ShelfEntryRepository entries, ReadingSessionRepository sessions,
            ProgressEntryRepository progress, CatalogBooks catalogBooks, BookCovers bookCovers) {
        this.entries = entries;
        this.sessions = sessions;
        this.progress = progress;
        this.catalogBooks = catalogBooks;
        this.bookCovers = bookCovers;
    }

    @Transactional(readOnly = true)
    List<Reading> of(UUID userId) {
        var open = sessions.openOf(userId);
        if (open.isEmpty()) {
            return List.of();
        }
        var bookIds = entries.findAllById(open.stream().map(ReadingSession::shelfEntryId).toList()).stream()
                .collect(Collectors.toMap(ShelfEntry::id, ShelfEntry::bookId));
        var latest = progress.latestOf(open.stream().map(ReadingSession::id).toList()).stream()
                .collect(Collectors.toMap(ProgressEntry::sessionId, Function.identity()));
        var books = catalogBooks.byIds(bookIds.values()).stream()
                .collect(Collectors.toMap(CatalogBook::id, Function.identity()));
        var covers = bookCovers.byBookId(bookIds.values());
        return open.stream()
                .filter(session -> books.containsKey(bookIds.get(session.shelfEntryId())))
                .map(session -> {
                    var bookId = bookIds.get(session.shelfEntryId());
                    return new Reading(books.get(bookId), covers.get(bookId),
                            Session.of(session, latest.get(session.id())));
                })
                .sorted(MOST_RECENT_ACTIVITY_FIRST)
                .toList();
    }

    record Reading(CatalogBook book, Cover cover, Session session) {

        Instant lastActivityAt() {
            return session.lastReadAt() != null ? session.lastReadAt() : session.startedAt();
        }
    }
}
