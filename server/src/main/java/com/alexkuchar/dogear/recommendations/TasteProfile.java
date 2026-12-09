package com.alexkuchar.dogear.recommendations;

import com.alexkuchar.dogear.tracking.ShelfStatus;
import com.alexkuchar.dogear.tracking.ShelvedBooks.ShelvedBook;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

record TasteProfile(Set<UUID> liked, Set<UUID> disliked, Set<UUID> excluded) {

    static final int MAX_BOOKS_PER_SIDE = 50;
    static final int LOWEST_LIKED_RATING = 4;
    static final int HIGHEST_DISLIKED_RATING = 2;

    static TasteProfile of(List<ShelvedBook> shelf, Map<UUID, Integer> ratings) {
        var newestFirst = shelf.stream()
                .sorted(Comparator.comparing(ShelvedBook::updatedAt).reversed())
                .toList();
        return new TasteProfile(
                newest(newestFirst, book -> liked(book, ratings.get(book.bookId()))),
                newest(newestFirst, book -> disliked(book, ratings.get(book.bookId()))),
                newestFirst.stream().map(ShelvedBook::bookId).collect(Collectors.toCollection(LinkedHashSet::new)));
    }

    static boolean liked(ShelvedBook book, Integer rating) {
        return book.status() == ShelfStatus.READ && (rating == null || rating >= LOWEST_LIKED_RATING);
    }

    static boolean disliked(ShelvedBook book, Integer rating) {
        return book.status() == ShelfStatus.DID_NOT_FINISH || rating != null && rating <= HIGHEST_DISLIKED_RATING;
    }

    boolean isCold() {
        return liked.isEmpty();
    }

    private static Set<UUID> newest(List<ShelvedBook> newestFirst, Predicate<ShelvedBook> side) {
        return newestFirst.stream()
                .filter(side)
                .limit(MAX_BOOKS_PER_SIDE)
                .map(ShelvedBook::bookId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
