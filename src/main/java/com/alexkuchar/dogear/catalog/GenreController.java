package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.catalog.BookAuthors.AuthorSummary;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.Arrays;
import java.util.List;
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
@RequestMapping("/api/v1/genres")
class GenreController {

    private static final List<GenreResponse> GENRES = Arrays.stream(Genre.values())
            .map(genre -> new GenreResponse(genre, genre.displayName()))
            .toList();
    private static final Sort BY_TITLE = Sort.by("title", "id");

    private final BookRepository books;
    private final BookAuthors bookAuthors;

    GenreController(BookRepository books, BookAuthors bookAuthors) {
        this.books = books;
        this.bookAuthors = bookAuthors;
    }

    @GetMapping
    List<GenreResponse> genres() {
        return GENRES;
    }

    @GetMapping("/{genre}/books")
    @Transactional(readOnly = true)
    PagedModel<BookSummary> books(
            @PathVariable String genre,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var books = this.books.findByGenresContaining(parse(genre), PageRequest.of(page, size, BY_TITLE));
        var authors = bookAuthors.of(books.getContent());
        return new PagedModel<>(books.map(book -> new BookSummary(book.id(), book.title(), authors.get(book.id()),
                book.firstPublishYear(), book.genres().stream().sorted().toList())));
    }

    private static Genre parse(String genre) {
        return Arrays.stream(Genre.values())
                .filter(value -> value.name().equals(genre))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No genre with this ID."));
    }

    record GenreResponse(Genre id, String name) {
    }

    record BookSummary(UUID id, String title, List<AuthorSummary> authors, Integer firstPublishYear,
            List<Genre> genres) {
    }
}
