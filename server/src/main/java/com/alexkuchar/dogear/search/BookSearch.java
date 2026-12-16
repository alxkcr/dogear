package com.alexkuchar.dogear.search;

import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import com.alexkuchar.dogear.catalog.BookCovers;
import com.alexkuchar.dogear.catalog.CatalogBooks;
import com.alexkuchar.dogear.catalog.Genre;
import com.alexkuchar.dogear.catalog.OpenLibrarySearch;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class BookSearch {

    static final int OPEN_LIBRARY_RESULTS = 10;

    private static final Logger log = LoggerFactory.getLogger(BookSearch.class);

    private final BookIndex bookIndex;
    private final CatalogBooks catalogBooks;
    private final OpenLibrarySearch openLibrary;
    private final BookCovers bookCovers;

    BookSearch(BookIndex bookIndex, CatalogBooks catalogBooks, OpenLibrarySearch openLibrary,
            BookCovers bookCovers) {
        this.bookIndex = bookIndex;
        this.catalogBooks = catalogBooks;
        this.openLibrary = openLibrary;
        this.bookCovers = bookCovers;
    }

    Results search(String text, Genre genre, String language, int page, int size) {
        try {
            var found = bookIndex.search(text, genre, language, page, size);
            return new Results(withCovers(found.documents().stream().map(SearchResult::of).toList()), found.total());
        } catch (IOException | ElasticsearchException exception) {
            log.warn("Elasticsearch search failed, answering from Postgres: {}", exception.getMessage());
            var found = catalogBooks.matching(text, genre, language, page, size);
            return new Results(
                    withCovers(found.books().stream().map(BookDocument::of).map(SearchResult::of).toList()),
                    found.total());
        }
    }

    List<SearchResult> openLibrary(String text, String language) {
        if (text == null || text.isBlank() || hasRelevantLocalHits(text, language)) {
            return List.of();
        }
        return openLibrary.search(text, language, OPEN_LIBRARY_RESULTS).stream().map(SearchResult::of).toList();
    }

    private List<SearchResult> withCovers(List<SearchResult> results) {
        var covers = bookCovers.byBookId(results.stream().map(SearchResult::id).toList());
        return results.stream().map(result -> result.withCover(covers.get(result.id()))).toList();
    }

    private boolean hasRelevantLocalHits(String text, String language) {
        try {
            return bookIndex.hasRelevantHits(text, language);
        } catch (IOException | ElasticsearchException exception) {
            log.warn("Elasticsearch search failed, checking Postgres for local hits: {}", exception.getMessage());
            return catalogBooks.matching(text, null, language, 0, 1).total() > 0;
        }
    }

    record Results(List<SearchResult> results, long total) {
    }
}
