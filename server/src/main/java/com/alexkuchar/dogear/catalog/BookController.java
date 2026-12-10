package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.catalog.BookAuthors.AuthorSummary;
import com.alexkuchar.dogear.catalog.BookCovers.Cover;
import com.alexkuchar.dogear.catalog.importing.OnDemandImport;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/books")
class BookController {

    private final BookRepository books;
    private final EditionRepository editions;
    private final BookAuthors bookAuthors;
    private final BookCovers bookCovers;
    private final OnDemandImport onDemandImport;
    private final TransactionTemplate readOnly;

    BookController(BookRepository books, EditionRepository editions, BookAuthors bookAuthors,
            BookCovers bookCovers, OnDemandImport onDemandImport, PlatformTransactionManager transactionManager) {
        this.books = books;
        this.editions = editions;
        this.bookAuthors = bookAuthors;
        this.bookCovers = bookCovers;
        this.onDemandImport = onDemandImport;
        this.readOnly = new TransactionTemplate(transactionManager);
        this.readOnly.setReadOnly(true);
    }

    @SecurityRequirements
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    BookResponse book(@PathVariable UUID id) {
        var book = books.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No book with this ID."));
        return bookResponse(book);
    }

    @SecurityRequirements
    @GetMapping("/isbn/{isbn}")
    IsbnLookupResponse byIsbn(@PathVariable String isbn) {
        var isbn13 = Isbn.toIsbn13(isbn);
        if (isbn13 == null) {
            throw new InvalidIsbnException();
        }
        return lookUp(isbn13)
                .or(() -> onDemandImport.importIsbn(isbn13) ? lookUp(isbn13) : Optional.empty())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No edition with this ISBN."));
    }

    @SecurityRequirements
    @GetMapping("/open-library/works/{workId}")
    BookResponse byOpenLibraryKey(@PathVariable @Pattern(regexp = OpenLibrarySearch.WORK_ID) String workId) {
        var key = "/works/" + workId;
        return readOnly.execute(status -> books.findByOpenLibraryKey(key).map(this::bookResponse))
                .or(() -> onDemandImport.importWork(key)
                        .flatMap(id -> readOnly.execute(status -> books.findById(id).map(this::bookResponse))))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Open Library has no work with this key."));
    }

    private Optional<IsbnLookupResponse> lookUp(String isbn13) {
        return readOnly.execute(status -> editions.findByIsbn13(isbn13).map(edition ->
                new IsbnLookupResponse(isbn13, editionResponse(edition), bookResponse(edition.book()))));
    }

    private static EditionResponse editionResponse(Edition edition) {
        return new EditionResponse(edition.id(), edition.openLibraryKey(), edition.isbn13(), edition.publisher(),
                edition.language(), edition.publishDate(), edition.pageCount());
    }

    private BookResponse bookResponse(Book book) {
        return new BookResponse(book.id(), book.openLibraryKey(), book.title(),
                bookAuthors.byBookId(Set.of(book)).get(book.id()), book.description(), book.firstPublishYear(),
                book.sortedGenres(), List.copyOf(book.subjects()),
                bookCovers.byBookId(Set.of(book.id())).get(book.id()), book.averageRating(), book.reviewCount());
    }

    record BookResponse(
            UUID id,
            String openLibraryKey,
            String title,
            List<AuthorSummary> authors,
            String description,
            Integer firstPublishYear,
            List<Genre> genres,
            List<String> subjects,
            Cover cover,
            Double averageRating,
            int reviewCount) {
    }

    record IsbnLookupResponse(String isbn, EditionResponse edition, BookResponse book) {
    }

    record EditionResponse(
            UUID id,
            String openLibraryKey,
            String isbn13,
            String publisher,
            String language,
            String publishDate,
            Integer pageCount) {
    }
}
