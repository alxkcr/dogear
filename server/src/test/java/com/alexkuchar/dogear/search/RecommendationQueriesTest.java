package com.alexkuchar.dogear.search;

import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Like;
import co.elastic.clients.elasticsearch._types.query_dsl.MoreLikeThisQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import com.alexkuchar.dogear.catalog.Genre;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RecommendationQueriesTest {

    private static final UUID LIKED = UUID.randomUUID();
    private static final UUID DISLIKED = UUID.randomUUID();
    private static final UUID SHELVED = UUID.randomUUID();

    @Test
    void findsBooksLikeTheLikedOnesOverGenresSubjectsAuthorsAndDescription() {
        var query = RecommendationQueries.similar(Set.of(LIKED), Set.of(), Set.of(LIKED), Set.of());

        var similar = query.bool().must().getFirst().moreLikeThis();
        assertThat(similar.fields()).containsExactlyInAnyOrder("genres", "subjects", "authors.name", "description");
        assertThat(likedIds(similar)).containsExactly(LIKED.toString());
    }

    @Test
    void downRanksBooksLikeTheDislikedOnes() {
        var query = RecommendationQueries.similar(Set.of(LIKED), Set.of(DISLIKED), Set.of(LIKED, DISLIKED), Set.of());

        var boosting = query.bool().must().getFirst().boosting();
        assertThat(likedIds(boosting.positive().moreLikeThis())).containsExactly(LIKED.toString());
        assertThat(likedIds(boosting.negative().moreLikeThis())).containsExactly(DISLIKED.toString());
        assertThat(boosting.negativeBoost()).isBetween(0.0, 1.0).isNotEqualTo(0.0);
    }

    @Test
    void excludesShelvedBooksFromSimilarBooks() {
        var query = RecommendationQueries.similar(Set.of(LIKED), Set.of(DISLIKED), Set.of(LIKED, DISLIKED, SHELVED), Set.of());

        assertThat(excludedIds(query))
                .containsExactlyInAnyOrder(LIKED.toString(), DISLIKED.toString(), SHELVED.toString());
    }

    @Test
    void similarBooksKeepToTheGivenGenres() {
        var query = RecommendationQueries.similar(Set.of(LIKED), Set.of(), Set.of(LIKED), Set.of(Genre.FANTASY));

        assertThat(genres(query)).containsExactly("FANTASY");
    }

    @Test
    void similarBooksWithoutGenresCoverTheWholeCatalog() {
        var query = RecommendationQueries.similar(Set.of(LIKED), Set.of(), Set.of(LIKED), Set.of());

        assertThat(query.bool().filter()).isEmpty();
    }

    @Test
    void topRatedKeepsToTheFavoriteGenresAndExcludesShelvedBooks() {
        var query = RecommendationQueries.topRated(Set.of(Genre.FANTASY, Genre.HORROR), Set.of(SHELVED));

        assertThat(genres(query)).containsExactlyInAnyOrder("FANTASY", "HORROR");
        assertThat(excludedIds(query)).containsExactly(SHELVED.toString());
    }

    @Test
    void topRatedWithoutFavoriteGenresCoversTheWholeCatalog() {
        var query = RecommendationQueries.topRated(Set.of(), Set.of());

        assertThat(query.bool().filter()).isEmpty();
        assertThat(query.bool().mustNot()).isEmpty();
    }

    @Test
    void topRatedSortsByAverageRatingThenReviewCount() {
        var sort = RecommendationQueries.TOP_RATED;

        assertThat(sort).extracting(option -> option.field().field())
                .containsExactly("averageRating", "reviewCount", "id");
        assertThat(sort).extracting(option -> option.field().order())
                .containsExactly(SortOrder.Desc, SortOrder.Desc, SortOrder.Asc);
    }

    private static List<String> genres(Query query) {
        return query.bool().filter().getFirst().terms().terms().value().stream()
                .map(value -> value.stringValue()).toList();
    }

    private static List<String> likedIds(MoreLikeThisQuery query) {
        return query.like().stream().map(Like::document).map(document -> document.id()).toList();
    }

    private static List<String> excludedIds(Query query) {
        return query.bool().mustNot().stream().flatMap(clause -> clause.ids().values().stream()).toList();
    }
}
