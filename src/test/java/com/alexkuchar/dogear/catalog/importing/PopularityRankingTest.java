package com.alexkuchar.dogear.catalog.importing;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PopularityRankingTest {

    @Test
    void ranksWorksByReadingLogEntriesAndRatingsTogether() {
        var readingLog = Stream.of(
                "/works/OL1W\t/books/OL10M\tWant to Read\t2026-01-08",
                "/works/OL2W\t\\N\tAlready Read\t2026-01-08",
                "/works/OL2W\t/books/OL20M\tCurrently Reading\t2026-01-09");
        var ratings = Stream.of(
                "/works/OL1W\t\\N\t5\t2018-06-20",
                "/works/OL1W\t/books/OL10M\t4\t2018-06-21",
                "/works/OL3W\t\\N\t3\t2018-06-20");

        var top = PopularityRanking.topWorks(readingLog, ratings, Stream.empty(), 10);

        assertThat(top).containsExactly("/works/OL1W", "/works/OL2W", "/works/OL3W");
    }

    @Test
    void keepsOnlyTheRequestedNumberOfWorks() {
        var readingLog = Stream.of(
                "/works/OL1W\t\\N\tWant to Read\t2026-01-08",
                "/works/OL2W\t\\N\tWant to Read\t2026-01-08",
                "/works/OL2W\t\\N\tWant to Read\t2026-01-08",
                "/works/OL3W\t\\N\tWant to Read\t2026-01-08",
                "/works/OL3W\t\\N\tWant to Read\t2026-01-08",
                "/works/OL3W\t\\N\tWant to Read\t2026-01-08");

        var top = PopularityRanking.topWorks(readingLog, Stream.empty(), Stream.empty(), 2);

        assertThat(top).containsExactly("/works/OL3W", "/works/OL2W");
    }

    @Test
    void breaksTiesByTheLowerOpenLibraryNumber() {
        var readingLog = Stream.of(
                "/works/OL900W\t\\N\tWant to Read\t2026-01-08",
                "/works/OL25W\t\\N\tWant to Read\t2026-01-08",
                "/works/OL100W\t\\N\tWant to Read\t2026-01-08");

        var top = PopularityRanking.topWorks(readingLog, Stream.empty(), Stream.empty(), 2);

        assertThat(top).containsExactly("/works/OL25W", "/works/OL100W");
    }

    @Test
    void creditsRedirectedWorksToTheirTarget() {
        var readingLog = Stream.of(
                "/works/OL1W\t\\N\tWant to Read\t2026-01-08",
                "/works/OL1W\t\\N\tWant to Read\t2026-01-08",
                "/works/OL7W\t\\N\tWant to Read\t2026-01-08",
                "/works/OL8W\t\\N\tWant to Read\t2026-01-08",
                "/works/OL8W\t\\N\tWant to Read\t2026-01-08");
        var ratings = Stream.of("/works/OL8W\t\\N\t5\t2018-06-20");
        var redirects = Stream.of(new Redirect("/works/OL8W", "/works/OL7W"));

        var top = PopularityRanking.topWorks(readingLog, ratings, redirects, 10);

        assertThat(top).containsExactly("/works/OL7W", "/works/OL1W");
    }

    @Test
    void skipsLinesThatAreNotWorkEntries() {
        var readingLog = Stream.of(
                "",
                "/works/OL1W",
                "/books/OL10M\t\\N\tWant to Read\t2026-01-08",
                "/works/OLxW\t\\N\tWant to Read\t2026-01-08",
                "/works/OL2W\t\\N\tWant to Read\t2026-01-08",
                "/works/OL3W\t/books/OL3");

        var top = PopularityRanking.topWorks(readingLog, Stream.empty(), Stream.empty(), 10);

        assertThat(top).containsExactly("/works/OL2W");
    }
}
