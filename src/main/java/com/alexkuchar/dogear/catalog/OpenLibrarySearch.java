package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.catalog.openlibrary.OpenLibraryClient;
import com.alexkuchar.dogear.catalog.openlibrary.OpenLibraryUnavailableException;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class OpenLibrarySearch {

    private static final Logger log = LoggerFactory.getLogger(OpenLibrarySearch.class);
    static final String WORK_ID = "OL\\d{1,18}W";
    private static final Pattern WORK_KEY = Pattern.compile("/works/" + WORK_ID);

    private final OpenLibraryClient openLibrary;
    private final JdbcClient jdbc;

    OpenLibrarySearch(OpenLibraryClient openLibrary, JdbcClient jdbc) {
        this.openLibrary = openLibrary;
        this.jdbc = jdbc;
    }

    public List<OpenLibraryBook> search(String text, String language, int limit, Collection<UUID> exceptBookIds) {
        JsonNode response;
        try {
            response = openLibrary.search(text, language, limit).orElse(null);
        } catch (OpenLibraryUnavailableException exception) {
            log.warn("Open Library search failed, answering with local results only: {}", exception.getMessage());
            return List.of();
        }
        if (response == null) {
            return List.of();
        }
        var books = response.path("docs").valueStream()
                .map(OpenLibrarySearch::book)
                .filter(Objects::nonNull)
                .toList();
        if (books.isEmpty() || exceptBookIds.isEmpty()) {
            return books;
        }
        var excluded = new HashSet<>(jdbc.sql("SELECT open_library_key FROM books WHERE id IN (:ids)")
                .param("ids", exceptBookIds)
                .query(String.class)
                .list());
        return books.stream().filter(book -> !excluded.contains(book.openLibraryKey())).toList();
    }

    private static OpenLibraryBook book(JsonNode doc) {
        var key = text(doc.path("key"));
        var title = text(doc.path("title"));
        if (key == null || !WORK_KEY.matcher(key).matches() || title == null) {
            return null;
        }
        var year = doc.path("first_publish_year");
        return new OpenLibraryBook(key, title, strings(doc.path("author_name")),
                year.isInt() ? year.asInt() : null, strings(doc.path("language")));
    }

    private static List<String> strings(JsonNode array) {
        return array.valueStream().map(OpenLibrarySearch::text).filter(Objects::nonNull).toList();
    }

    private static String text(JsonNode node) {
        return node.isString() && !node.stringValue().isBlank() ? node.stringValue() : null;
    }

    public record OpenLibraryBook(
            String openLibraryKey,
            String title,
            List<String> authorNames,
            Integer firstPublishYear,
            List<String> languages) {
    }
}
