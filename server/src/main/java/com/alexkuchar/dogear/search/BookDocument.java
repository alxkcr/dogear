package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.catalog.CatalogBooks.CatalogBook;
import com.alexkuchar.dogear.catalog.Genre;
import java.util.List;
import java.util.UUID;

record BookDocument(
        UUID id,
        String title,
        String description,
        List<String> subjects,
        List<Author> authors,
        Integer firstPublishYear,
        List<Genre> genres,
        List<String> languages,
        Double averageRating,
        Integer reviewCount) {

    static BookDocument of(CatalogBook book) {
        return new BookDocument(book.id(), book.title(), book.description(), book.subjects(),
                book.authors().stream().map(author -> new Author(author.id(), author.name())).toList(),
                book.firstPublishYear(), book.genres(), book.languages(), book.averageRating(),
                book.reviewCount());
    }

    record Author(UUID id, String name) {
    }
}
