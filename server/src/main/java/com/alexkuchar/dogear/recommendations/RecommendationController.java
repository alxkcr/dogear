package com.alexkuchar.dogear.recommendations;

import com.alexkuchar.dogear.catalog.Genre;
import com.alexkuchar.dogear.search.SimilarBooks.Book;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.io.IOException;
import java.util.UUID;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class RecommendationController {

    private static final int MAX_RESULT_WINDOW = 10_000;

    private final Recommendations recommendations;

    RecommendationController(Recommendations recommendations) {
        this.recommendations = recommendations;
    }

    @GetMapping("/api/v1/me/recommendations")
    PagedModel<Book> recommendations(
            @RequestParam(required = false) Genre genre,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Jwt jwt) throws IOException {
        if ((long) (page + 1) * size > MAX_RESULT_WINDOW) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only the first " + MAX_RESULT_WINDOW + " recommendations can be paged through.");
        }
        var found = recommendations.forReader(UUID.fromString(jwt.getSubject()), genre, page, size);
        return new PagedModel<>(new PageImpl<>(found.books(), PageRequest.of(page, size), found.total()));
    }
}
