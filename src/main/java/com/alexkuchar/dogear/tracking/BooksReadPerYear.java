package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.tracking.UserShelves.YearCount;
import java.time.Clock;
import java.time.Instant;
import java.time.Year;
import java.util.Collection;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

final class BooksReadPerYear {

    private BooksReadPerYear() {
    }

    static List<YearCount> count(Collection<Instant> finishedAt, Clock clock) {
        var currentYear = Year.now(clock).getValue();
        var perYear = finishedAt.stream()
                .map(instant -> instant.atZone(clock.getZone()).getYear())
                .collect(Collectors.groupingBy(year -> year, TreeMap::new, Collectors.counting()));
        var firstYear = perYear.isEmpty() ? currentYear : Math.min(perYear.firstKey(), currentYear);
        var lastYear = perYear.isEmpty() ? currentYear : Math.max(perYear.lastKey(), currentYear);
        return IntStream.rangeClosed(firstYear, lastYear)
                .mapToObj(year -> new YearCount(year, perYear.getOrDefault(year, 0L).intValue()))
                .toList();
    }
}
