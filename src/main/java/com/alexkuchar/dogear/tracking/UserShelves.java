package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.catalog.BookCovers.Cover;
import com.alexkuchar.dogear.catalog.CatalogBooks.CatalogBook;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class UserShelves {

    private final Shelf shelf;
    private final Clock clock;

    UserShelves(Shelf shelf, Clock clock) {
        this.shelf = shelf;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Overview overview(UUID userId) {
        var entries = shelf.list(userId, null, Pageable.unpaged(Shelf.MOST_RECENTLY_UPDATED_FIRST)).getContent();
        var books = entries.stream()
                .map(entry -> new ShelvedBook(entry.book(), entry.cover(), entry.status(), entry.addedAt(),
                        entry.updatedAt()))
                .toList();
        var finishedAt = entries.stream()
                .filter(entry -> entry.status() == ShelfStatus.READ)
                .map(Shelf.Entry::updatedAt)
                .toList();
        return new Overview(books, BooksReadPerYear.count(finishedAt, clock));
    }

    public record Overview(List<ShelvedBook> books, List<YearCount> booksReadPerYear) {
    }

    public record ShelvedBook(CatalogBook book, Cover cover, ShelfStatus status, Instant addedAt,
            Instant updatedAt) {
    }

    public record YearCount(int year, int booksRead) {
    }
}
