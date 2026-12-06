package com.alexkuchar.dogear.covers;

import com.alexkuchar.dogear.catalog.CatalogBooks;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
class CoverRemoval {

    private final CatalogBooks catalogBooks;
    private final CoverRecords records;
    private final CoverStorage storage;
    private final TransactionTemplate transaction;

    CoverRemoval(CatalogBooks catalogBooks, CoverRecords records, CoverStorage storage,
            PlatformTransactionManager transactionManager) {
        this.catalogBooks = catalogBooks;
        this.records = records;
        this.storage = storage;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    boolean remove(UUID bookId) {
        var book = catalogBooks.coverIdOf(bookId);
        if (book.isEmpty()) {
            return false;
        }
        var coverIds = new HashSet<>(records.storedCoverIds(Set.of(bookId)).values());
        var currentCoverId = book.get().coverId();
        if (currentCoverId != null) {
            coverIds.add(currentCoverId);
        }
        transaction.executeWithoutResult(status -> {
            coverIds.forEach(records::markCoverRemoved);
            records.record(bookId, currentCoverId, CoverStatus.REMOVED);
        });
        coverIds.forEach(storage::delete);
        return true;
    }
}
