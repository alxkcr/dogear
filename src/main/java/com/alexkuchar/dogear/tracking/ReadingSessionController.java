package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.tracking.ReadingSessions.PageCount;
import com.alexkuchar.dogear.tracking.ReadingSessions.ProgressUpdate;
import com.alexkuchar.dogear.tracking.ReadingSessions.Session;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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
@RequestMapping("/api/v1/me/shelf/{bookId}")
class ReadingSessionController {

    private final ReadingSessions sessions;

    ReadingSessionController(ReadingSessions sessions) {
        this.sessions = sessions;
    }

    @GetMapping("/sessions")
    PagedModel<Session> sessions(
            @PathVariable UUID bookId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Jwt jwt) {
        var pageable = PageRequest.of(page, size, ReadingSessions.MOST_RECENTLY_STARTED_FIRST);
        return new PagedModel<>(sessions.list(userId(jwt), bookId, pageable));
    }

    @PatchMapping("/sessions/{sessionId}")
    Session changePageCount(@PathVariable UUID bookId, @PathVariable UUID sessionId,
            @Valid @RequestBody PageCountRequest request, @AuthenticationPrincipal Jwt jwt) {
        return sessions.changePageCount(userId(jwt), bookId, sessionId,
                new PageCount(request.editionId(), request.totalPages()));
    }

    @GetMapping("/sessions/{sessionId}/progress")
    PagedModel<ProgressUpdate> history(
            @PathVariable UUID bookId,
            @PathVariable UUID sessionId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Jwt jwt) {
        var pageable = PageRequest.of(page, size, ReadingSessions.MOST_RECENT_FIRST);
        return new PagedModel<>(sessions.history(userId(jwt), bookId, sessionId, pageable));
    }

    @PostMapping("/progress")
    @ResponseStatus(HttpStatus.CREATED)
    Session recordProgress(@PathVariable UUID bookId, @Valid @RequestBody ProgressRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return sessions.recordProgress(userId(jwt), bookId, request.currentPage());
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    record PageCountRequest(UUID editionId, @Positive Integer totalPages) {
    }

    record ProgressRequest(@NotNull @Min(0) Integer currentPage) {
    }
}
