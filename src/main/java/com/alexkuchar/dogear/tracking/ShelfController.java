package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.catalog.BookCovers.Cover;
import com.alexkuchar.dogear.catalog.CatalogBooks.CatalogBook;
import com.alexkuchar.dogear.tracking.ReadingSessions.PageCount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/shelf")
class ShelfController {

    private final Shelf shelf;

    ShelfController(Shelf shelf) {
        this.shelf = shelf;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ShelfEntryResponse add(@Valid @RequestBody AddRequest request, @AuthenticationPrincipal Jwt jwt) {
        return ShelfEntryResponse.of(shelf.add(userId(jwt), request.bookId(), request.status(),
                new PageCount(request.editionId(), request.totalPages())));
    }

    @GetMapping
    PagedModel<ShelfEntryResponse> list(
            @RequestParam(required = false) ShelfStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Jwt jwt) {
        var pageable = PageRequest.of(page, size, Shelf.MOST_RECENTLY_UPDATED_FIRST);
        return new PagedModel<>(shelf.list(userId(jwt), status, pageable).map(ShelfEntryResponse::of));
    }

    @GetMapping("/{bookId}")
    ShelfEntryResponse entry(@PathVariable UUID bookId, @AuthenticationPrincipal Jwt jwt) {
        return ShelfEntryResponse.of(shelf.get(userId(jwt), bookId));
    }

    @PatchMapping("/{bookId}")
    ShelfEntryResponse changeStatus(@PathVariable UUID bookId, @Valid @RequestBody ChangeStatusRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ShelfEntryResponse.of(shelf.changeStatus(userId(jwt), bookId, request.status(),
                new PageCount(request.editionId(), request.totalPages())));
    }

    @DeleteMapping("/{bookId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable UUID bookId, @AuthenticationPrincipal Jwt jwt) {
        shelf.remove(userId(jwt), bookId);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    record AddRequest(@NotNull UUID bookId, @NotNull ShelfStatus status, UUID editionId,
            @Positive Integer totalPages) {
    }

    record ChangeStatusRequest(@NotNull ShelfStatus status, UUID editionId, @Positive Integer totalPages) {
    }

    record ShelfEntryResponse(BookResponse book, ShelfStatus status, Instant addedAt, Instant updatedAt) {

        static ShelfEntryResponse of(Shelf.Entry entry) {
            return new ShelfEntryResponse(BookResponse.of(entry.book(), entry.cover()), entry.status(),
                    entry.addedAt(), entry.updatedAt());
        }
    }

    record BookResponse(UUID id, String title, List<CatalogBook.Author> authors, Cover cover) {

        static BookResponse of(CatalogBook book, Cover cover) {
            return new BookResponse(book.id(), book.title(), book.authors(), cover);
        }
    }
}
