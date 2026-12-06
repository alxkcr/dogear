package com.alexkuchar.dogear.covers;

import com.alexkuchar.dogear.shared.JobStatus;
import java.net.URI;
import java.util.UUID;
import org.springframework.batch.core.job.JobExecutionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class CoverController {

    private final CoverFetchLauncher launcher;
    private final CoverRemoval removal;

    CoverController(CoverFetchLauncher launcher, CoverRemoval removal) {
        this.launcher = launcher;
        this.removal = removal;
    }

    @PostMapping("/api/v1/admin/cover-fetch")
    ResponseEntity<JobStatus> startFetch(@RequestParam(required = false) Long limit) throws JobExecutionException {
        if (limit != null && limit < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The limit must be at least 1.");
        }
        var execution = launcher.start(limit);
        return ResponseEntity.accepted()
                .location(URI.create("/api/v1/admin/jobs/" + execution.getId()))
                .body(JobStatus.of(execution));
    }

    @DeleteMapping("/api/v1/admin/books/{bookId}/cover")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable UUID bookId) {
        removal.remove(bookId);
    }
}
