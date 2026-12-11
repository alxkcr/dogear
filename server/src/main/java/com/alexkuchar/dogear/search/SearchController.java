package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.catalog.Genre;
import com.alexkuchar.dogear.shared.JobStatus;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import org.springframework.batch.core.job.JobExecutionException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class SearchController {

    private static final int MAX_RESULT_WINDOW = 10_000;

    private final BookSearch bookSearch;
    private final SearchReindexLauncher launcher;

    SearchController(BookSearch bookSearch, SearchReindexLauncher launcher) {
        this.bookSearch = bookSearch;
        this.launcher = launcher;
    }

    @SecurityRequirements
    @GetMapping("/api/v1/books/search")
    PagedModel<SearchResult> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Genre genre,
            @RequestParam(required = false) @Pattern(regexp = "[a-z]{2,8}") String language,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        if ((long) (page + 1) * size > MAX_RESULT_WINDOW) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only the first " + MAX_RESULT_WINDOW + " results can be paged through.");
        }
        var found = bookSearch.search(q, genre, language, page, size);
        return new PagedModel<>(new PageImpl<>(found.results(), PageRequest.of(page, size), found.total()));
    }

    @SecurityRequirements
    @GetMapping("/api/v1/books/search/open-library")
    PagedModel<SearchResult> searchOpenLibrary(
            @RequestParam @NotBlank String q,
            @RequestParam(required = false) @Pattern(regexp = "[a-z]{2,8}") String language) {
        var found = bookSearch.openLibrary(q, language);
        return new PagedModel<>(new PageImpl<>(found, PageRequest.of(0, BookSearch.OPEN_LIBRARY_RESULTS),
                found.size()));
    }

    @PostMapping("/api/v1/admin/search-reindex")
    ResponseEntity<JobStatus> reindex() throws JobExecutionException {
        var execution = launcher.start();
        return ResponseEntity.accepted()
                .location(URI.create("/api/v1/admin/jobs/" + execution.getId()))
                .body(JobStatus.of(execution));
    }
}
