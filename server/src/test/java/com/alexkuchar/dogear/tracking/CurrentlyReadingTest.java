package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.tracking.CurrentlyReading.Reading;
import com.alexkuchar.dogear.tracking.ReadingSessions.Session;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CurrentlyReadingTest {

    private static final Instant NOON = Instant.parse("2026-12-08T12:00:00Z");

    @Test
    void lastActivityIsTheLastReadTimeOrTheStartWhenNothingWasRead() {
        assertThat(reading(NOON, NOON.plusSeconds(60)).lastActivityAt()).isEqualTo(NOON.plusSeconds(60));
        assertThat(reading(NOON, null).lastActivityAt()).isEqualTo(NOON);
    }

    @Test
    void mostRecentActivityComesFirst() {
        var startedLong = reading(NOON.minusSeconds(3600), NOON.plusSeconds(120));
        var justStarted = reading(NOON.plusSeconds(60), null);
        var readEarlier = reading(NOON.minusSeconds(60), NOON);

        assertThat(List.of(readEarlier, justStarted, startedLong).stream()
                .sorted(CurrentlyReading.MOST_RECENT_ACTIVITY_FIRST).toList())
                .containsExactly(startedLong, justStarted, readEarlier);
    }

    private static Reading reading(Instant startedAt, Instant lastReadAt) {
        return new Reading(null, null, new Session(UUID.randomUUID(), null, 300, 0, 0,
                SessionOutcome.IN_PROGRESS, startedAt, null, lastReadAt));
    }
}
