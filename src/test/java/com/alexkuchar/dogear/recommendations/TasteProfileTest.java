package com.alexkuchar.dogear.recommendations;

import com.alexkuchar.dogear.tracking.ShelfStatus;
import com.alexkuchar.dogear.tracking.ShelvedBooks.ShelvedBook;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.alexkuchar.dogear.tracking.ShelfStatus.DID_NOT_FINISH;
import static com.alexkuchar.dogear.tracking.ShelfStatus.READ;
import static com.alexkuchar.dogear.tracking.ShelfStatus.READING;
import static com.alexkuchar.dogear.tracking.ShelfStatus.WANT_TO_READ;
import static org.assertj.core.api.Assertions.assertThat;

class TasteProfileTest {

    private static final Instant NOW = Instant.parse("2026-12-08T12:00:00Z");

    @ParameterizedTest
    @CsvSource(nullValues = "none", value = {
            "READ, none, LIKED",
            "READ, 5, LIKED",
            "READ, 4, LIKED",
            "READ, 3, NEUTRAL",
            "READ, 2, DISLIKED",
            "READ, 1, DISLIKED",
            "DID_NOT_FINISH, none, DISLIKED",
            "DID_NOT_FINISH, 4, DISLIKED",
            "READING, none, NEUTRAL",
            "READING, 4, NEUTRAL",
            "READING, 2, DISLIKED",
            "WANT_TO_READ, none, NEUTRAL"})
    void classifiesAShelvedBookByStatusAndRating(ShelfStatus status, Integer rating, String expected) {
        var book = UUID.randomUUID();
        var ratings = rating == null ? Map.<UUID, Integer>of() : Map.of(book, rating);

        var profile = TasteProfile.of(List.of(new ShelvedBook(book, status, NOW)), ratings);

        assertThat(profile.liked().contains(book)).isEqualTo(expected.equals("LIKED"));
        assertThat(profile.disliked().contains(book)).isEqualTo(expected.equals("DISLIKED"));
    }

    @Test
    void excludesEveryShelvedBook() {
        var shelf = List.of(
                new ShelvedBook(UUID.randomUUID(), READ, NOW),
                new ShelvedBook(UUID.randomUUID(), READING, NOW),
                new ShelvedBook(UUID.randomUUID(), WANT_TO_READ, NOW),
                new ShelvedBook(UUID.randomUUID(), DID_NOT_FINISH, NOW));

        var profile = TasteProfile.of(shelf, Map.of());

        assertThat(profile.excluded()).containsExactlyInAnyOrderElementsOf(
                shelf.stream().map(ShelvedBook::bookId).toList());
    }

    @Test
    void isColdWithoutLikedBooks() {
        var disliked = new ShelvedBook(UUID.randomUUID(), DID_NOT_FINISH, NOW);
        var liked = new ShelvedBook(UUID.randomUUID(), READ, NOW);

        assertThat(TasteProfile.of(List.of(), Map.of()).isCold()).isTrue();
        assertThat(TasteProfile.of(List.of(disliked), Map.of()).isCold()).isTrue();
        assertThat(TasteProfile.of(List.of(liked, disliked), Map.of()).isCold()).isFalse();
    }

    @Test
    void keepsOnlyTheMostRecentlyShelvedBooksPerSide() {
        var shelf = new ArrayList<ShelvedBook>();
        IntStream.range(0, TasteProfile.MAX_BOOKS_PER_SIDE + 5).forEach(minutes -> {
            shelf.add(new ShelvedBook(UUID.randomUUID(), READ, NOW.minusSeconds(60L * minutes)));
            shelf.add(new ShelvedBook(UUID.randomUUID(), DID_NOT_FINISH, NOW.minusSeconds(60L * minutes)));
        });
        var newestLiked = shelf.getFirst().bookId();
        var oldestLiked = shelf.get(shelf.size() - 2).bookId();

        var profile = TasteProfile.of(shelf.reversed(), Map.of());

        assertThat(profile.liked()).hasSize(TasteProfile.MAX_BOOKS_PER_SIDE).contains(newestLiked)
                .doesNotContain(oldestLiked);
        assertThat(profile.disliked()).hasSize(TasteProfile.MAX_BOOKS_PER_SIDE);
        assertThat(profile.excluded()).hasSize(shelf.size());
    }
}
