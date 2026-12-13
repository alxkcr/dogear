# Recommendations

Readers get Book recommendations based on what they liked and disliked (ADR 0009). The `recommendations` module builds a taste profile from the reader's shelf and ratings and asks the search index for similar Books. It reads the shelf through `ShelvedBooks` (tracking), ratings through `ReaderRatings` (reviews), favorite genres through `UserAccounts` (accounts) and queries the index through `SimilarBooks` (search).

## Endpoint

```sh
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/v1/me/recommendations?genre=FANTASY&page=0&size=20"
```

The response is a page of Books with `id`, `title`, `authors`, `firstPublishYear`, `genres`, `averageRating` and `reviewCount`. `genre` is optional and keeps the recommendations to Books of that genre; an unknown genre is a 400. `page` starts at zero and `size` can be 1–100. Only the first 10,000 recommendations can be paged through. Before the first index is built, the page is empty.

## Taste profile

| Shelf status and rating | Counts as |
|---|---|
| `READ`, unrated or rated 4–5 | Liked |
| `DID_NOT_FINISH`, any rating | Disliked |
| Any status, rated 1–2 | Disliked |
| Anything else (`READ` rated 3, unrated `READING`, `WANT_TO_READ`) | Neither |

A rating is the reader's own review of the Book. The profile keeps the 50 most recently shelved liked Books and the 50 most recently shelved disliked Books. Every shelved Book, whatever its status, is left out of the recommendations.

## Similar Books

With at least one liked Book, recommendations come from an Elasticsearch `more_like_this` query over `genres`, `subjects`, `authors.name` and `description`, liking the liked Books. If the reader has disliked Books, a `boosting` query multiplies the score of Books that are also like the disliked ones by 0.2, so they sink without disappearing. Results are ordered by score.

## Cold start

A reader without liked Books gets the top-rated Books in their favorite genres (`PATCH /api/v1/me` with `favoriteGenres`), ordered by average rating, then review count. Books without reviews come last. A reader without favorite genres gets the top-rated Books of the whole catalog. A `genre` in the request replaces the favorite genres.

## Index

The index mapping gained `description` and `subjects` for this. After deploying the change, run a reindex (`POST /api/v1/admin/search-reindex`); until then, live index updates fail against the strict mapping and stay queued for retry, and recommendations only match on genres and authors.

## Tests

`TasteProfileTest` covers the liked/disliked classification, the exclusion of shelved Books and the profile limit. `RecommendationQueriesTest` covers the query: fields, down-ranking, exclusion, genre filter and sort order. `RecommendationsApiTest` seeds Books into Postgres, reindexes and checks the scenarios end to end: likes, dislikes from `DID_NOT_FINISH` and low ratings, cold start, the genre filter, exclusion and paging.
