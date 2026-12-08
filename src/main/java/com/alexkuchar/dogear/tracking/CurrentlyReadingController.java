package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.catalog.CatalogBooks.CatalogBook;
import com.alexkuchar.dogear.tracking.CurrentlyReading.Reading;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CurrentlyReadingController {

    private final CurrentlyReading currentlyReading;

    CurrentlyReadingController(CurrentlyReading currentlyReading) {
        this.currentlyReading = currentlyReading;
    }

    @GetMapping("/api/v1/me/reading")
    List<ReadingResponse> reading(@AuthenticationPrincipal Jwt jwt) {
        return currentlyReading.of(UUID.fromString(jwt.getSubject())).stream().map(ReadingResponse::of).toList();
    }

    record ReadingResponse(UUID bookId, String title, List<CatalogBook.Author> authors, String coverUrl,
            int currentPage, int totalPages, int percentage, Instant lastReadAt, Instant startedAt) {

        static ReadingResponse of(Reading reading) {
            var session = reading.session();
            return new ReadingResponse(reading.book().id(), reading.book().title(), reading.book().authors(),
                    reading.cover() == null ? null : reading.cover().medium(), session.currentPage(),
                    session.totalPages(), session.percentage(), session.lastReadAt(), session.startedAt());
        }
    }
}
