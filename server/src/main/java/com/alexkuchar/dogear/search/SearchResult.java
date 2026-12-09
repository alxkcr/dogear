package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.catalog.Genre;
import com.alexkuchar.dogear.catalog.OpenLibrarySearch.OpenLibraryBook;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.UUID;

record SearchResult(
        UUID id,
        String openLibraryKey,
        String title,
        List<Author> authors,
        Integer firstPublishYear,
        List<Genre> genres,
        List<String> languages,
        Double averageRating,
        Integer reviewCount,
        Source source) {

    static SearchResult of(BookDocument document) {
        return new SearchResult(document.id(), null, document.title(),
                document.authors().stream().map(author -> new Author(author.id(), author.name())).toList(),
                document.firstPublishYear(), document.genres(), document.languages(), document.averageRating(),
                document.reviewCount() == null ? 0 : document.reviewCount(), Source.DOGEAR);
    }

    static SearchResult of(OpenLibraryBook book) {
        return new SearchResult(null, book.openLibraryKey(), book.title(),
                book.authorNames().stream().map(name -> new Author(null, name)).toList(),
                book.firstPublishYear(), List.of(), book.languages(), null, null, Source.OPENLIBRARY);
    }

    record Author(UUID id, String name) {
    }

    enum Source {
        @JsonProperty("dogear") DOGEAR,
        @JsonProperty("openlibrary") OPENLIBRARY
    }
}
