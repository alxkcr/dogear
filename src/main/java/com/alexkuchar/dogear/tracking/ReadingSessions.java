package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.catalog.CatalogBooks;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class ReadingSessions {

    static final Sort MOST_RECENTLY_STARTED_FIRST = Sort.by(Sort.Order.desc("startedAt"), Sort.Order.asc("id"));
    static final Sort MOST_RECENT_FIRST = Sort.by(Sort.Order.desc("id"));

    private final ShelfEntryRepository entries;
    private final ReadingSessionRepository sessions;
    private final ProgressEntryRepository progress;
    private final CatalogBooks catalogBooks;
    private final Clock clock;

    ReadingSessions(ShelfEntryRepository entries, ReadingSessionRepository sessions,
            ProgressEntryRepository progress, CatalogBooks catalogBooks, Clock clock) {
        this.entries = entries;
        this.sessions = sessions;
        this.progress = progress;
        this.catalogBooks = catalogBooks;
        this.clock = clock;
    }

    void statusChanged(UUID shelfEntryId, UUID bookId, ShelfStatus from, ShelfStatus to, PageCount pageCount,
            Instant now) {
        if (from == to) {
            return;
        }
        if (from == ShelfStatus.READING) {
            sessions.findByShelfEntryIdAndOutcome(shelfEntryId, SessionOutcome.IN_PROGRESS)
                    .ifPresent(open -> open.close(outcomeOf(to), now));
        }
        if (to == ShelfStatus.READING) {
            var resolved = resolve(bookId, pageCount);
            sessions.saveAndFlush(new ReadingSession(shelfEntryId, resolved.editionId(), resolved.totalPages(), now));
        }
    }

    @Transactional(readOnly = true)
    Page<Session> list(UUID userId, UUID bookId, Pageable pageable) {
        var page = sessions.findByShelfEntryId(shelved(userId, bookId).id(), pageable);
        var latest = progress.latestOf(page.getContent().stream().map(ReadingSession::id).toList()).stream()
                .collect(Collectors.toMap(ProgressEntry::sessionId, Function.identity()));
        return page.map(session -> Session.of(session, latest.get(session.id())));
    }

    @Transactional
    Session changePageCount(UUID userId, UUID bookId, UUID sessionId, PageCount pageCount) {
        var session = sessions.findByIdAndShelfEntryId(sessionId, lockShelved(userId, bookId).id())
                .orElseThrow(TrackingProblems::sessionNotFound);
        var resolved = resolve(bookId, pageCount);
        var latest = latestOf(session);
        new Progress(latest == null ? 0 : latest.page(), resolved.totalPages());
        session.changePageCount(resolved.editionId(), resolved.totalPages());
        return Session.of(session, latest);
    }

    @Transactional
    Session recordProgress(UUID userId, UUID bookId, int currentPage) {
        var session = sessions.findByShelfEntryIdAndOutcome(lockShelved(userId, bookId).id(),
                SessionOutcome.IN_PROGRESS).orElseThrow(TrackingProblems::noOpenSession);
        new Progress(currentPage, session.totalPages());
        return Session.of(session, progress.save(new ProgressEntry(session.id(), currentPage, now())));
    }

    @Transactional(readOnly = true)
    Page<ProgressUpdate> history(UUID userId, UUID bookId, UUID sessionId, Pageable pageable) {
        var session = sessions.findByIdAndShelfEntryId(sessionId, shelved(userId, bookId).id())
                .orElseThrow(TrackingProblems::sessionNotFound);
        return progress.findBySessionId(session.id(), pageable)
                .map(entry -> new ProgressUpdate(entry.page(), entry.recordedAt()));
    }

    private ProgressEntry latestOf(ReadingSession session) {
        return progress.latestOf(List.of(session.id())).stream().findFirst().orElse(null);
    }

    private PageCount resolve(UUID bookId, PageCount requested) {
        if (requested.editionId() == null) {
            if (requested.totalPages() == null) {
                throw TrackingProblems.totalPagesRequired();
            }
            return requested;
        }
        var edition = catalogBooks.edition(bookId, requested.editionId())
                .orElseThrow(TrackingProblems::editionNotFound);
        var totalPages = requested.totalPages() != null ? requested.totalPages() : edition.pageCount();
        if (totalPages == null || totalPages <= 0) {
            throw TrackingProblems.totalPagesRequired();
        }
        return new PageCount(edition.id(), totalPages);
    }

    private static SessionOutcome outcomeOf(ShelfStatus status) {
        return status == ShelfStatus.READ ? SessionOutcome.FINISHED : SessionOutcome.ABANDONED;
    }

    private ShelfEntry shelved(UUID userId, UUID bookId) {
        return entries.findByUserIdAndBookId(userId, bookId).orElseThrow(TrackingProblems::notShelved);
    }

    private ShelfEntry lockShelved(UUID userId, UUID bookId) {
        return entries.lockByUserIdAndBookId(userId, bookId).orElseThrow(TrackingProblems::notShelved);
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    record PageCount(UUID editionId, Integer totalPages) {
    }

    record Session(UUID id, UUID editionId, int totalPages, int currentPage, int percentage,
            SessionOutcome outcome, Instant startedAt, Instant endedAt, Instant lastReadAt) {

        static Session of(ReadingSession session, ProgressEntry latest) {
            var current = new Progress(latest == null ? 0 : latest.page(), session.totalPages());
            return new Session(session.id(), session.editionId(), session.totalPages(), current.currentPage(),
                    current.percentage(), session.outcome(), session.startedAt(), session.endedAt(),
                    latest == null ? null : latest.recordedAt());
        }
    }

    record ProgressUpdate(int page, Instant recordedAt) {
    }
}
