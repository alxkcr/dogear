package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.catalog.Genre;
import com.alexkuchar.dogear.shared.JobStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.UUID;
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

    private final BookIndex bookIndex;
    private final SearchReindexLauncher launcher;

    SearchController(BookIndex bookIndex, SearchReindexLauncher launcher) {
        this.bookIndex = bookIndex;
        this.launcher = launcher;
    }

    @GetMapping("/api/v1/books/search")
    PagedModel<SearchResult> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Genre genre,
            @RequestParam(required = false) @Pattern(regexp = "[a-z]{2,8}") String language,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) throws IOException {
        if ((long) (page + 1) * size > MAX_RESULT_WINDOW) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only the first " + MAX_RESULT_WINDOW + " results can be paged through.");
        }
        var result = bookIndex.search(q, genre, language, page, size);
        var results = result.documents().stream().map(SearchResult::of).toList();
        return new PagedModel<>(new PageImpl<>(results, PageRequest.of(page, size), result.total()));
    }

    @PostMapping("/api/v1/admin/search-reindex")
    ResponseEntity<JobStatus> reindex() throws JobExecutionException {
        var execution = launcher.start();
        return ResponseEntity.accepted()
                .location(URI.create("/api/v1/admin/jobs/" + execution.getId()))
                .body(JobStatus.of(execution));
    }

    record SearchResult(
            UUID id,
            String title,
            List<Author> authors,
            Integer firstPublishYear,
            List<Genre> genres,
            List<String> languages) {

        static SearchResult of(BookDocument document) {
            return new SearchResult(document.id(), document.title(),
                    document.authors().stream().map(author -> new Author(author.id(), author.name())).toList(),
                    document.firstPublishYear(), document.genres(), document.languages());
        }

        record Author(UUID id, String name) {
        }
    }
}
