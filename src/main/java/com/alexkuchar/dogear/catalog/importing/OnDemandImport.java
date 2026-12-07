package com.alexkuchar.dogear.catalog.importing;

import com.alexkuchar.dogear.catalog.BookPersisted;
import com.alexkuchar.dogear.catalog.BookUpdated;
import com.alexkuchar.dogear.catalog.openlibrary.OpenLibraryClient;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

@Component
public class OnDemandImport {

    private static final int MAX_REDIRECT_HOPS = 5;

    private final OpenLibraryClient openLibrary;
    private final CatalogImportStore store;
    private final TransactionTemplate transaction;
    private final ApplicationEventPublisher events;

    OnDemandImport(OpenLibraryClient openLibrary, CatalogImportStore store, TransactionTemplate transaction,
            ApplicationEventPublisher events) {
        this.openLibrary = openLibrary;
        this.store = store;
        this.transaction = transaction;
        this.events = events;
    }

    public boolean importIsbn(String isbn13) {
        var edition = openLibrary.editionByIsbn(isbn13).map(DumpRecords::edition).orElse(null);
        if (edition == null || edition.key() == null || edition.workKeys().isEmpty()) {
            return false;
        }
        var work = fetchWork(edition.workKeys().getFirst()).orElse(null);
        if (work == null) {
            return false;
        }
        save(work, List.of(edition.withIsbn(isbn13)));
        return true;
    }

    public Optional<UUID> importWork(String workKey) {
        return fetchWork(workKey).map(work -> save(work, List.of()));
    }

    private Optional<FetchedWork> fetchWork(String workKey) {
        var work = resolve(workKey).map(DumpRecords::work).orElse(null);
        if (work == null || !work.isComplete()) {
            return Optional.empty();
        }
        var authors = new ArrayList<AuthorRecord>();
        for (var authorKey : work.authorKeys()) {
            resolve(authorKey).map(DumpRecords::author)
                    .filter(author -> author.key() != null && author.name() != null)
                    .ifPresent(authors::add);
        }
        var linkedWork = work.withAuthorKeys(authors.stream().map(AuthorRecord::key).distinct().toList());
        return Optional.of(new FetchedWork(linkedWork, authors));
    }

    private UUID save(FetchedWork fetched, List<EditionRecord> editions) {
        var work = fetched.work();
        return transaction.execute(status -> {
            var saved = store.saveOnDemand(work, fetched.authors(), editions);
            if (saved.created()) {
                events.publishEvent(new BookPersisted(saved.id(), work.key()));
            } else if (!editions.isEmpty()) {
                events.publishEvent(new BookUpdated(saved.id(), work.key()));
            }
            return saved.id();
        });
    }

    private Optional<JsonNode> resolve(String key) {
        var current = key;
        for (var hop = 0; hop <= MAX_REDIRECT_HOPS; hop++) {
            var record = openLibrary.byKey(current);
            var target = record.map(DumpRecords::redirectTarget).orElse(null);
            if (target == null) {
                return record;
            }
            current = target;
        }
        return Optional.empty();
    }

    private record FetchedWork(WorkRecord work, List<AuthorRecord> authors) {
    }
}
