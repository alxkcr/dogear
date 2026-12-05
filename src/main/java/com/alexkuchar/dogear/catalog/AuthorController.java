package com.alexkuchar.dogear.catalog;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/authors")
class AuthorController {

    private static final Sort BY_TITLE = Sort.by("title", "id");

    private final AuthorRepository authors;
    private final BookRepository books;
    private final BookAuthors bookAuthors;

    AuthorController(AuthorRepository authors, BookRepository books, BookAuthors bookAuthors) {
        this.authors = authors;
        this.books = books;
        this.bookAuthors = bookAuthors;
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    AuthorResponse author(@PathVariable UUID id) {
        var author = find(id);
        return new AuthorResponse(author.id(), author.openLibraryKey(), author.name(), author.bio(),
                author.birthDate(), author.deathDate());
    }

    @GetMapping("/{id}/books")
    @Transactional(readOnly = true)
    PagedModel<BookSummary> books(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var author = find(id);
        return BookSummary.pageOf(
                books.findByAuthorKeysContaining(author.openLibraryKey(), PageRequest.of(page, size, BY_TITLE)),
                bookAuthors);
    }

    private Author find(UUID id) {
        return authors.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No author with this ID."));
    }

    record AuthorResponse(UUID id, String openLibraryKey, String name, String bio, String birthDate,
            String deathDate) {
    }
}
