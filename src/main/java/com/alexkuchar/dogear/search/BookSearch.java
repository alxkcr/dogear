package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.catalog.Genre;
import com.alexkuchar.dogear.catalog.OpenLibrarySearch;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class BookSearch {

    static final int FALLBACK_THRESHOLD = 5;
    static final int OPEN_LIBRARY_RESULTS = 10;

    private final BookIndex bookIndex;
    private final OpenLibrarySearch openLibrary;

    BookSearch(BookIndex bookIndex, OpenLibrarySearch openLibrary) {
        this.bookIndex = bookIndex;
        this.openLibrary = openLibrary;
    }

    Results search(String text, Genre genre, String language, int page, int size) throws IOException {
        var local = bookIndex.search(text, genre, language, page, size);
        if (local.total() >= FALLBACK_THRESHOLD || text == null || text.isBlank() || genre != null) {
            return new Results(local.documents().stream().map(SearchResult::of).toList(), local.total());
        }
        var all = new ArrayList<SearchResult>();
        var allLocal = page == 0 && local.total() <= size
                ? local.documents()
                : bookIndex.search(text, genre, language, 0, FALLBACK_THRESHOLD).documents();
        allLocal.stream().map(SearchResult::of).forEach(all::add);
        openLibrary.booksNotInCatalog(text, language, OPEN_LIBRARY_RESULTS).stream()
                .map(SearchResult::of)
                .forEach(all::add);
        var from = Math.min((long) page * size, all.size());
        var to = Math.min(from + size, all.size());
        return new Results(all.subList((int) from, (int) to), all.size());
    }

    record Results(List<SearchResult> results, long total) {
    }
}
