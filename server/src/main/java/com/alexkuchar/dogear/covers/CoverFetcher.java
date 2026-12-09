package com.alexkuchar.dogear.covers;

import com.alexkuchar.dogear.catalog.CatalogBooks.BookCoverId;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Component
class CoverFetcher {

    private final CoversApi coversApi;
    private final CoverStorage storage;
    private final CoverRecords records;
    private final TransactionTemplate ownTransaction;

    CoverFetcher(CoversApi coversApi, CoverStorage storage, CoverRecords records,
            PlatformTransactionManager transactionManager) {
        this.coversApi = coversApi;
        this.storage = storage;
        this.records = records;
        this.ownTransaction = new TransactionTemplate(transactionManager);
        this.ownTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    Optional<CoverStatus> fetch(BookCoverId book) {
        if (book.coverId() == null || records.statusOf(book.bookId()).isPresent()) {
            return Optional.empty();
        }
        long coverId = book.coverId();
        if (records.isRemoved(coverId)) {
            return Optional.of(record(book, CoverStatus.REMOVED));
        }
        if (storage.contains(coverId)) {
            return Optional.of(record(book, CoverStatus.STORED));
        }
        var images = coversApi.fetch(coverId);
        if (images.isEmpty()) {
            return Optional.of(record(book, CoverStatus.MISSING));
        }
        storage.store(coverId, images.get());
        var status = record(book, CoverStatus.STORED);
        if (status == CoverStatus.REMOVED) {
            storage.delete(coverId);
        }
        return Optional.of(status);
    }

    private CoverStatus record(BookCoverId book, CoverStatus status) {
        return ownTransaction.execute(transaction -> {
            records.lock(book.coverId());
            var recorded = records.isRemoved(book.coverId()) ? CoverStatus.REMOVED : status;
            records.record(book.bookId(), book.coverId(), recorded);
            return recorded;
        });
    }
}
