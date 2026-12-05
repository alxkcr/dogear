package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.catalog.BookAuthors.AuthorSummary;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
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

    BookController(BookRepository books, EditionRepository editions, BookAuthors bookAuthors) {
        this.books = books;
        this.editions = editions;
        this.bookAuthors = bookAuthors;
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    BookResponse book(@PathVariable UUID id) {
        var book = books.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No book with this ID."));
        return bookResponse(book);
    }

    @GetMapping("/isbn/{isbn}")
    @Transactional(readOnly = true)
    IsbnLookupResponse byIsbn(@PathVariable String isbn) {
        var isbn13 = Isbn.toIsbn13(isbn);
        if (isbn13 == null) {
            throw new InvalidIsbnException();
        }
        var edition = editions.findByIsbn13(isbn13)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No edition with this ISBN."));
        return new IsbnLookupResponse(isbn13, editionResponse(edition), bookResponse(edition.book()));
    }

    private static EditionResponse editionResponse(Edition edition) {
        return new EditionResponse(edition.id(), edition.openLibraryKey(), edition.isbn13(), edition.publisher(),
                edition.language(), edition.publishDate(), edition.pageCount());
    }

    private BookResponse bookResponse(Book book) {
        return new BookResponse(book.id(), book.openLibraryKey(), book.title(),
                bookAuthors.byBookId(Set.of(book)).get(book.id()), book.description(), book.firstPublishYear(),
                book.sortedGenres(), List.copyOf(book.subjects()));
    }

    record BookResponse(
            UUID id,
            String openLibraryKey,
            String title,
            List<AuthorSummary> authors,
            String description,
            Integer firstPublishYear,
            List<Genre> genres,
            List<String> subjects) {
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
