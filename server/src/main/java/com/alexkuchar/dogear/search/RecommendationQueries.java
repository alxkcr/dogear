package com.alexkuchar.dogear.search;

import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.SortOptions;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Like;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import com.alexkuchar.dogear.catalog.Genre;
import java.util.List;
import java.util.Set;
import java.util.UUID;

final class RecommendationQueries {

    static final List<String> SIMILARITY_FIELDS = List.of("genres", "subjects", "authors.name", "description");
    static final double NEGATIVE_BOOST = 0.2;
    static final int MAX_QUERY_TERMS = 50;

    static final List<SortOptions> TOP_RATED = List.of(
            descending("averageRating"),
            descending("reviewCount"),
            SortOptions.of(sort -> sort.field(field -> field.field("id").order(SortOrder.Asc))));

    private RecommendationQueries() {
    }

    static Query similar(Set<UUID> liked, Set<UUID> disliked, Set<UUID> excluded, Set<Genre> genres) {
        var positive = moreLikeThis(liked);
        var relevance = disliked.isEmpty()
                ? positive
                : Query.of(q -> q.boosting(boosting -> boosting
                        .positive(positive)
                        .negative(moreLikeThis(disliked))
                        .negativeBoost(NEGATIVE_BOOST)));
        return Query.of(q -> q.bool(bool -> bool.must(relevance).filter(inGenres(genres)).mustNot(excluding(excluded))));
    }

    static Query topRated(Set<Genre> genres, Set<UUID> excluded) {
        return Query.of(q -> q.bool(bool -> bool.filter(inGenres(genres)).mustNot(excluding(excluded))));
    }

    private static List<Query> inGenres(Set<Genre> genres) {
        if (genres.isEmpty()) {
            return List.of();
        }
        var values = genres.stream().map(genre -> FieldValue.of(genre.name())).toList();
        return List.of(Query.of(q -> q.terms(terms -> terms.field("genres").terms(t -> t.value(values)))));
    }

    private static Query moreLikeThis(Set<UUID> books) {
        var likes = books.stream()
                .map(id -> Like.of(like -> like.document(document -> document.id(id.toString()))))
                .toList();
        return Query.of(q -> q.moreLikeThis(similar -> similar
                .fields(SIMILARITY_FIELDS)
                .like(likes)
                .minTermFreq(1)
                .minDocFreq(1)
                .maxQueryTerms(MAX_QUERY_TERMS)));
    }

    private static List<Query> excluding(Set<UUID> books) {
        if (books.isEmpty()) {
            return List.of();
        }
        var ids = books.stream().map(UUID::toString).toList();
        return List.of(Query.of(q -> q.ids(i -> i.values(ids))));
    }

    private static SortOptions descending(String field) {
        return SortOptions.of(sort -> sort.field(f -> f.field(field).order(SortOrder.Desc).missing("_last")));
    }
}
