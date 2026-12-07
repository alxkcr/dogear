package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.catalog.openlibrary.OpenLibraryClient;
import com.alexkuchar.dogear.catalog.openlibrary.OpenLibraryUnavailableException;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class OpenLibrarySearch {

    private static final Logger log = LoggerFactory.getLogger(OpenLibrarySearch.class);
    private static final Pattern WORK_KEY = Pattern.compile("/works/OL\\d{1,18}W");

    private final OpenLibraryClient openLibrary;
    private final JdbcClient jdbc;

    OpenLibrarySearch(OpenLibraryClient openLibrary, JdbcClient jdbc) {
        this.openLibrary = openLibrary;
        this.jdbc = jdbc;
    }

    public List<OpenLibraryBook> booksNotInCatalog(String text, String language, int limit) {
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
                .filter(book -> book != null)
                .toList();
        if (books.isEmpty()) {
            return books;
        }
        var known = new HashSet<>(jdbc.sql("SELECT open_library_key FROM books WHERE open_library_key IN (:keys)")
                .param("keys", books.stream().map(OpenLibraryBook::openLibraryKey).toList())
                .query(String.class)
                .list());
        return books.stream().filter(book -> !known.contains(book.openLibraryKey())).toList();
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
        return array.valueStream().map(OpenLibrarySearch::text).filter(text -> text != null).toList();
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
