package com.alexkuchar.dogear.catalog;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.Arrays;
import java.util.List;
import org.springframework.data.domain.PageRequest;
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

    private final BookRepository books;
    private final BookAuthors bookAuthors;
    private final BookCovers bookCovers;

    GenreController(BookRepository books, BookAuthors bookAuthors,
            BookCovers bookCovers) {
        this.books = books;
        this.bookAuthors = bookAuthors;
        this.bookCovers = bookCovers;
    }

    @SecurityRequirements
    @GetMapping
    List<GenreResponse> genres() {
        return GENRES;
    }

    @SecurityRequirements
    @GetMapping("/{genre}/books")
    @Transactional(readOnly = true)
    PagedModel<BookSummary> books(
            @PathVariable String genre,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var pageable = PageRequest.of(page, size, BookSummary.BY_TITLE);
        return BookSummary.pageOf(books.findByGenresContaining(parse(genre), pageable), bookAuthors, bookCovers);
    }

    private static Genre parse(String genre) {
        return Arrays.stream(Genre.values())
                .filter(value -> value.name().equals(genre))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No genre with this ID."));
    }

    record GenreResponse(Genre id, String name) {
    }
}
