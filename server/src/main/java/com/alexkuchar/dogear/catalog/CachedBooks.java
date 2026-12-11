package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.catalog.BookAuthors.AuthorSummary;
import com.alexkuchar.dogear.catalog.BookController.EditionResponse;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
class CachedBooks {

    private final BookRepository books;
    private final EditionRepository editions;
    private final BookAuthors bookAuthors;
    private final TransactionTemplate readOnly;

    CachedBooks(BookRepository books, EditionRepository editions, BookAuthors bookAuthors,
            PlatformTransactionManager transactionManager) {
        this.books = books;
        this.editions = editions;
        this.bookAuthors = bookAuthors;
        this.readOnly = new TransactionTemplate(transactionManager);
        this.readOnly.setReadOnly(true);
    }

    @Cacheable(cacheNames = CatalogCaches.BOOKS, unless = "#result == null")
    public Optional<BookDetails> byId(UUID id) {
        return readOnly.execute(status -> books.findById(id).map(this::details));
    }

    @Cacheable(cacheNames = CatalogCaches.ISBNS, unless = "#result == null")
    public Optional<IsbnEdition> byIsbn(String isbn13) {
        return readOnly.execute(status -> editions.findByIsbn13(isbn13).map(edition -> new IsbnEdition(
                edition.book().id(),
                new EditionResponse(edition.id(), edition.openLibraryKey(), edition.isbn13(), edition.publisher(),
                        edition.language(), edition.publishDate(), edition.pageCount()))));
    }

    private BookDetails details(Book book) {
        return new BookDetails(book.id(), book.openLibraryKey(), book.title(),
                bookAuthors.byBookId(Set.of(book)).get(book.id()), book.description(), book.firstPublishYear(),
                book.sortedGenres(), List.copyOf(book.subjects()), book.averageRating(), book.reviewCount());
    }

    record BookDetails(
            UUID id,
            String openLibraryKey,
            String title,
            List<AuthorSummary> authors,
            String description,
            Integer firstPublishYear,
            List<Genre> genres,
            List<String> subjects,
            Double averageRating,
            int reviewCount) {
    }

    record IsbnEdition(UUID bookId, EditionResponse edition) {
    }
}
