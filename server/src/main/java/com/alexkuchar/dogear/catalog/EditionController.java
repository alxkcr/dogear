package com.alexkuchar.dogear.catalog;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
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
@RequestMapping("/api/v1/books/{bookId}/editions")
class EditionController {

    private static final Sort BY_KEY = Sort.by("openLibraryKey");

    private final BookRepository books;
    private final EditionRepository editions;

    EditionController(BookRepository books, EditionRepository editions) {
        this.books = books;
        this.editions = editions;
    }

    @SecurityRequirements
    @GetMapping
    @Transactional(readOnly = true)
    PagedModel<EditionResponse> editions(
            @PathVariable UUID bookId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        if (!books.existsById(bookId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No book with this ID.");
        }
        return new PagedModel<>(editions.findByBookId(bookId, PageRequest.of(page, size, BY_KEY))
                .map(edition -> new EditionResponse(edition.id(), edition.openLibraryKey(), edition.isbn13(),
                        edition.publisher(), edition.language(), edition.publishDate(), edition.pageCount())));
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
