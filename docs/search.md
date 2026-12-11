# Search

Readers search Books by free text in Elasticsearch (ADR 0013). Postgres stays the source of truth; the index is rebuilt from it.

## Searching

```sh
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/v1/books/search?q=tolkein&genre=FANTASY&language=eng&page=0&size=20"
```

| Parameter | Meaning |
|---|---|
| `q` | Free text over title and author names. Optional; without it every Book matches the filters. |
| `genre` | One of the 26 genre IDs from `GET /api/v1/genres`. Unknown IDs answer `400`. |
| `language` | Language code of any of the Book's Editions, as Open Library writes it (`eng`, `ger`, `spa`, ...). |
| `page`, `size` | Zero-based page and page size (1–100). Only the first 10,000 results can be paged through. |

The response is a page of Books with their authors, genres and Edition languages, each with `source: dogear`. Search never asks Open Library; that is a [separate endpoint](#open-library-search). Before the first index is built, search answers an empty page.

## Postgres fallback

If Elasticsearch is unreachable, answers with an error or doesn't answer within `dogear.search.timeout` (default `1s`), `BookSearch` answers from Postgres instead (ADR 0021). `CatalogBooks.matching` matches the query against titles and author names with `pg_trgm` word similarity (threshold 0.5, so `Tolkein` still finds Tolkien and `hunger gam` finds The Hunger Games), applies the same `genre` and `language` filters and pages the same way. Results are ranked by the best title or author similarity, then average rating, then title. The response has the same shape. Trigram GIN indexes on `books.title` and `authors.name` come from migration V19.

The fallback matches less than Elasticsearch: no phonetic matching, no accent folding and no matching across title and author in one query (`dune herbert`).

## Open Library search

```sh
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/v1/books/search/open-library?q=kraniche&language=ger"
```

Asks Open Library's `/search.json` for up to 10 works (`OpenLibrarySearch` in the catalog), but only when the local search has no relevant hit: a Book counts as relevant when every word of `q` matches its title or an author, allowing typos (`hary`) and unfinished words (`pott`). If Elasticsearch is down, any Postgres match counts. Works Dogear already has are left out. The response has the search page shape with every result marked `source: openlibrary`; results have no `id` and no genres, and carry `openLibraryKey` (`/works/OL…W`), title, author names, first publication year and languages. `q` is required, `language` is passed on. Like search, it needs no token, so guests can use it.

The app calls this endpoint after a longer typing pause than the local search, so local results always appear first. Open Library answers are cached in Redis for 10 minutes, keyed by the lowercased, trimmed query, `language` and limit (see [Cache](cache.md)). Failures are not cached. If Open Library fails, times out or its circuit breaker is open, the endpoint answers an empty page.

Opening an Open Library result persists it:

```sh
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/v1/books/open-library/works/OL27448W"
```

The path is `/api/v1/books/open-library` followed by the result's `openLibraryKey`. A known work answers the local Book; otherwise the work and its authors are fetched and stored like an ISBN fallback (see [catalog import](catalog-import.md#on-demand-import)), without an Edition. The answer is the Dogear Book, the same shape as `GET /api/v1/books/{id}`. A work Open Library doesn't know is 404, a malformed key 400 and an unreachable Open Library 503.

## Matching

One index, one language-agnostic analysis chain (`server/src/main/resources/search/books-index.json`):

| Field | Analysis | Catches |
|---|---|---|
| `title`, `authors.name` | standard tokenizer, lowercase, ASCII folding; fuzzy matching (`AUTO`) at query time | Typos (`Atomic Habbits`) and umlauts or accents (`Godel` finds `Gödel`) |
| `title.prefix`, `authors.name.prefix` | the same plus an edge-n-gram filter (2–20) at index time | Search as you type (`hunger gam`) |
| `authors.name.phonetic` | the same plus Double Metaphone | Author names that sound alike (`Tolkein`, `Kwelo` finds Coelho) |

Exact title matches weigh most, then authors, prefixes and phonetic matches. A small boost of `log(1 + averageRating)` is added to the score. Average ratings come from reviews (see [Reviews](reviews.md)); a Book without reviews gets no boost. Dogear results carry `averageRating` and `reviewCount`; Open Library results leave them out. Results are their own `SearchResult` shape, not the index document.

The index also holds each Book's `description` and `subjects` with the `folded` analyzer. Search doesn't match on them; [recommendations](recommendations.md) use them to find similar Books.

Phonetic matching needs the `analysis-phonetic` plugin. `server/docker/elasticsearch/Dockerfile` installs it on top of `elasticsearch:9.5.6`; Compose and the Testcontainers tests both build that image.

## Live updates

Books persisted or changed outside a bulk import reach the index without a reindex (ADR 0002). The catalog publishes `BookPersisted` when an ISBN lookup fetches a new Book from Open Library and `BookUpdated` when it adds another Edition to a known Book or a review changes the Book's average rating. Spring Modulith stores each event in `event_publication` in the same transaction as the change. After the commit, `BookIndexUpdater` reads the Book from Postgres and writes its document through the `books` alias and, while a reindex runs, through the `books-building` alias that points at the index being built, so neither misses the change. Updates of the same Book take a Postgres advisory lock for that Book, so a slow write of an older read can't overwrite a newer document. Both writes require the alias to exist, so an update racing a reindex that swaps the alias or discards its index fails and is retried instead of recreating a deleted index. The reindex only creates documents that aren't there yet, so a Book updated while it runs keeps its newer document. Before the first reindex there is no index and the update is skipped; the first reindex reads the Book from Postgres anyway.

If Elasticsearch is down or slow, the delivery fails and stays in `event_publication`. `FailedEventRetry` resubmits failed deliveries every `dogear.events.retry-interval` (default `1m`) until one succeeds. Elasticsearch requests time out after `spring.elasticsearch.socket-timeout` (default `30s`), so a hanging cluster fails the delivery instead of blocking it.

A catalog import doesn't publish per-Book events. It upserts thousands of Books at once and triggers a full reindex when it completes.

## Reindexing

```sh
curl -i -X POST -H "Authorization: Bearer $ADMIN_TOKEN" http://localhost:8080/api/v1/admin/search-reindex
curl -H "Authorization: Bearer $ADMIN_TOKEN" http://localhost:8080/api/v1/admin/jobs/{id}
```

`POST` answers `202 Accepted` with the job status and a `Location` header pointing at the status endpoint, or `409` while a reindex is running. A completed catalog import triggers a reindex on its own; if one is already running, the trigger is retried with the other failed event publications.

The `searchReindex` job runs three steps:

| Step | Does |
|---|---|
| `createIndex` | Creates a new index `books-<timestamp>` |
| `indexBooks` | Reads Books from Postgres in chunks of 500 and bulk-indexes them |
| `swapAlias` | Points the `books` alias at the new index in one atomic update and deletes older `books-*` indices |

Searches read through the alias, so they never see a half-built index. A failed reindex deletes its new index and leaves the alias where it was. Failed reindexes are not resumed; start a new one.
