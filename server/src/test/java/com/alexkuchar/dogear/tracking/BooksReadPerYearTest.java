package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.tracking.UserShelves.YearCount;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BooksReadPerYearTest {

    private static final Clock MID_2026 = Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void withNothingReadOnlyTheCurrentYearIsShownAtZero() {
        assertThat(BooksReadPerYear.count(List.of(), MID_2026)).containsExactly(new YearCount(2026, 0));
    }

    @Test
    void countsBooksByTheYearTheyWereFinished() {
        var finished = List.of(
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2025-12-31T23:59:59Z"),
                Instant.parse("2026-05-01T10:00:00Z"));

        assertThat(BooksReadPerYear.count(finished, MID_2026))
                .containsExactly(new YearCount(2025, 1), new YearCount(2026, 2));
    }

    @Test
    void yearsWithoutFinishedBooksUpToTheCurrentYearAreShownAtZero() {
        var finished = List.of(Instant.parse("2023-03-01T00:00:00Z"));

        assertThat(BooksReadPerYear.count(finished, MID_2026)).containsExactly(
                new YearCount(2023, 1), new YearCount(2024, 0), new YearCount(2025, 0), new YearCount(2026, 0));
    }

    @Test
    void yearsFollowTheClocksZone() {
        var tokyo = Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneOffset.ofHours(9));
        var finished = List.of(Instant.parse("2025-12-31T20:00:00Z"));

        assertThat(BooksReadPerYear.count(finished, tokyo)).containsExactly(new YearCount(2026, 1));
    }
}
