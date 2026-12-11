package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.catalog.openlibrary.OpenLibraryUnavailableException;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class OpenLibrarySearch {

    private static final Logger log = LoggerFactory.getLogger(OpenLibrarySearch.class);
    static final String WORK_ID = "OL\\d{1,18}W";

    private final OpenLibrarySearchResults results;
    private final JdbcClient jdbc;

    OpenLibrarySearch(OpenLibrarySearchResults results, JdbcClient jdbc) {
        this.results = results;
        this.jdbc = jdbc;
    }

    public List<OpenLibraryBook> search(String text, String language, int limit) {
        List<OpenLibraryBook> books;
        try {
            books = results.fetch(normalized(text), language, limit).books();
        } catch (OpenLibraryUnavailableException exception) {
            log.warn("Open Library search failed: {}", exception.getMessage());
            return List.of();
        }
        if (books.isEmpty()) {
            return books;
        }
        var known = new HashSet<>(jdbc.sql("SELECT open_library_key FROM books WHERE open_library_key IN (:keys)")
                .param("keys", books.stream().map(OpenLibraryBook::openLibraryKey).toList())
                .query(String.class)
                .list());
        return books.stream().filter(book -> !known.contains(book.openLibraryKey())).toList();
    }

    private static String normalized(String text) {
        return text.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public record OpenLibraryBook(
            String openLibraryKey,
            String title,
            List<String> authorNames,
            Integer firstPublishYear,
            List<String> languages) {
    }
}
