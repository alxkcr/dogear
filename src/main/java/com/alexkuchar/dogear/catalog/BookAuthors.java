package com.alexkuchar.dogear.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
class BookAuthors {

    private final AuthorRepository authors;

    BookAuthors(AuthorRepository authors) {
        this.authors = authors;
    }

    Map<UUID, List<AuthorSummary>> byBookId(Collection<Book> books) {
        var keys = books.stream().flatMap(book -> book.authorKeys().stream()).collect(Collectors.toSet());
        var authorsByKey = keys.isEmpty() ? Map.<String, Author>of() : authors.findByOpenLibraryKeyIn(keys).stream()
                .collect(Collectors.toMap(Author::openLibraryKey, Function.identity()));
        return books.stream().collect(Collectors.toMap(Book::id, book -> book.authorKeys().stream()
                .map(authorsByKey::get)
                .filter(Objects::nonNull)
                .map(author -> new AuthorSummary(author.id(), author.name()))
                .toList()));
    }

    record AuthorSummary(UUID id, String name) {
    }
}
