package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.catalog.OpenLibrarySearch.OpenLibraryBook;
import com.alexkuchar.dogear.catalog.openlibrary.OpenLibraryClient;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
class OpenLibrarySearchResults {

    private static final Pattern WORK_KEY = Pattern.compile("/works/" + OpenLibrarySearch.WORK_ID);

    private final OpenLibraryClient openLibrary;

    OpenLibrarySearchResults(OpenLibraryClient openLibrary) {
        this.openLibrary = openLibrary;
    }

    @Cacheable(cacheNames = CatalogCaches.OPEN_LIBRARY_SEARCH, key = "#language + ':' + #limit + ':' + #text")
    public Hits fetch(String text, String language, int limit) {
        var books = openLibrary.search(text, language, limit)
                .map(response -> response.path("docs").valueStream()
                        .map(OpenLibrarySearchResults::book)
                        .filter(Objects::nonNull)
                        .toList())
                .orElse(List.of());
        return new Hits(books);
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
        return array.valueStream().map(OpenLibrarySearchResults::text).filter(Objects::nonNull).toList();
    }

    private static String text(JsonNode node) {
        return node.isString() && !node.stringValue().isBlank() ? node.stringValue() : null;
    }

    record Hits(List<OpenLibraryBook> books) {
    }
}
