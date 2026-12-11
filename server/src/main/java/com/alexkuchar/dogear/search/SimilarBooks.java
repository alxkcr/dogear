package com.alexkuchar.dogear.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.SortOptions;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import com.alexkuchar.dogear.catalog.Genre;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class SimilarBooks {

    private final ElasticsearchClient client;

    SimilarBooks(ElasticsearchClient client) {
        this.client = client;
    }

    public BookPage like(Set<UUID> liked, Set<UUID> disliked, Set<UUID> excluded, Set<Genre> genres, int page,
            int size) throws IOException {
        return search(RecommendationQueries.similar(liked, disliked, excluded, genres), List.of(), page, size);
    }

    public BookPage topRated(Set<Genre> genres, Set<UUID> excluded, int page, int size) throws IOException {
        return search(RecommendationQueries.topRated(genres, excluded), RecommendationQueries.TOP_RATED, page, size);
    }

    private BookPage search(Query query, List<SortOptions> sort, int page, int size) throws IOException {
        try {
            var response = client.search(request -> request
                    .index(BookIndex.ALIAS)
                    .query(query)
                    .sort(sort)
                    .from(page * size)
                    .size(size)
                    .trackTotalHits(total -> total.enabled(true)), BookDocument.class);
            var total = response.hits().total() == null ? 0 : response.hits().total().value();
            return new BookPage(response.hits().hits().stream().map(hit -> Book.of(hit.source())).toList(), total);
        } catch (ElasticsearchException exception) {
            if (exception.status() == HttpStatus.NOT_FOUND.value()) {
                return new BookPage(List.of(), 0);
            }
            throw exception;
        }
    }

    public record BookPage(List<Book> books, long total) {
    }

    public record Book(
            UUID id,
            String title,
            List<Author> authors,
            Integer firstPublishYear,
            List<Genre> genres,
            Double averageRating,
            int reviewCount) {

        static Book of(BookDocument document) {
            return new Book(document.id(), document.title(),
                    document.authors().stream().map(author -> new Author(author.id(), author.name())).toList(),
                    document.firstPublishYear(), document.genres(), document.averageRating(),
                    document.reviewCount() == null ? 0 : document.reviewCount());
        }

        public record Author(UUID id, String name) {
        }
    }
}
