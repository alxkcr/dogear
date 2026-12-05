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
    private final BookAuthors bookAuthors;

    BookController(BookRepository books, BookAuthors bookAuthors) {
        this.books = books;
        this.bookAuthors = bookAuthors;
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    BookResponse book(@PathVariable UUID id) {
        var book = books.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No book with this ID."));
        return new BookResponse(book.id(), book.openLibraryKey(), book.title(), bookAuthors.of(Set.of(book)).get(id),
                book.description(), book.firstPublishYear(), book.genres().stream().sorted().toList(),
                List.copyOf(book.subjects()));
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
}
