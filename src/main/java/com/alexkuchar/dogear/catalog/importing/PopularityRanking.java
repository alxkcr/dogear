package com.alexkuchar.dogear.catalog.importing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.stream.Stream;

final class PopularityRanking {

    private static final int MAX_REDIRECT_HOPS = 10;
    private static final Comparator<Popularity> LEAST_POPULAR_FIRST = Comparator
            .comparingLong(Popularity::count)
            .thenComparing(Popularity::work, Comparator.reverseOrder());

    private PopularityRanking() {
    }

    static List<String> topWorks(Stream<String> readingLogLines, Stream<String> ratingsLines,
            Stream<Redirect> redirects, int limit) {
        var counts = new LongLongHashMap();
        readingLogLines.forEach(line -> count(line, counts));
        ratingsLines.forEach(line -> count(line, counts));
        creditRedirectTargets(redirects, counts);
        return top(counts, limit);
    }

    private static void count(String line, LongLongHashMap counts) {
        var first = line.indexOf('\t');
        if (first < 0) {
            return;
        }
        var second = line.indexOf('\t', first + 1);
        var third = second < 0 ? -1 : line.indexOf('\t', second + 1);
        if (third < 0) {
            return;
        }
        var work = KeyKind.WORK.number(line, 0, first);
        if (work > 0) {
            counts.add(work, 1);
        }
    }

    private static void creditRedirectTargets(Stream<Redirect> redirects, LongLongHashMap counts) {
        var targets = new LongLongHashMap();
        redirects.forEach(redirect -> {
            var source = KeyKind.WORK.number(redirect.source());
            var target = KeyKind.WORK.number(redirect.target());
            if (source > 0 && target > 0) {
                targets.put(source, target);
            }
        });
        targets.forEach((source, ignored) -> {
            var moved = counts.take(source);
            if (moved > 0) {
                counts.add(finalTarget(source, targets), moved);
            }
        });
    }

    private static long finalTarget(long source, LongLongHashMap targets) {
        var current = source;
        for (var hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
            var next = targets.get(current);
            if (next == 0) {
                return current;
            }
            current = next;
        }
        return current;
    }

    private static List<String> top(LongLongHashMap counts, int limit) {
        var heap = new PriorityQueue<Popularity>(LEAST_POPULAR_FIRST);
        counts.forEach((work, count) -> {
            if (count <= 0 || limit <= 0) {
                return;
            }
            var candidate = new Popularity(work, count);
            if (heap.size() < limit) {
                heap.add(candidate);
            } else if (LEAST_POPULAR_FIRST.compare(candidate, heap.peek()) > 0) {
                heap.poll();
                heap.add(candidate);
            }
        });
        var ranked = new ArrayList<Popularity>(heap);
        ranked.sort(LEAST_POPULAR_FIRST.reversed());
        return ranked.stream().map(entry -> KeyKind.WORK.key(entry.work())).toList();
    }

    private record Popularity(long work, long count) {
    }
}
