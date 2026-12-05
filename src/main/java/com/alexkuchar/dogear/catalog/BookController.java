package com.alexkuchar.dogear.catalog;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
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
    private final AuthorRepository authors;

    BookController(BookRepository books, AuthorRepository authors) {
        this.books = books;
        this.authors = authors;
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    BookResponse book(@PathVariable UUID id) {
        var book = books.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No book with this ID."));
        var authorsByKey = authors.findByOpenLibraryKeyIn(book.authorKeys()).stream()
                .collect(Collectors.toMap(Author::openLibraryKey, Function.identity()));
        var bookAuthors = book.authorKeys().stream()
                .map(authorsByKey::get)
                .filter(Objects::nonNull)
                .map(author -> new AuthorSummary(author.id(), author.name()))
                .toList();
        return new BookResponse(book.id(), book.openLibraryKey(), book.title(), bookAuthors, book.description(),
                book.firstPublishYear(), List.copyOf(book.subjects()));
    }

    record BookResponse(
            UUID id,
            String openLibraryKey,
            String title,
            List<AuthorSummary> authors,
            String description,
            Integer firstPublishYear,
            List<String> subjects) {
    }

    record AuthorSummary(UUID id, String name) {
    }
}
