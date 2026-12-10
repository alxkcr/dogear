# Catalog import

The catalog is seeded from Open Library's monthly dumps (ADR 0003). An admin starts the import; it ranks works by popularity and upserts the top N as Books, with their Editions and Authors.

## Running it

```sh
curl -X POST -H "Authorization: Bearer $ADMIN_TOKEN" http://localhost:8080/api/v1/admin/catalog-import
curl -H "Authorization: Bearer $ADMIN_TOKEN" http://localhost:8080/api/v1/admin/jobs/{id}
```

`POST` answers `202 Accepted` with the job status and a `Location` header pointing at the status endpoint. It answers `409` while an import is running. If the last import failed or was interrupted, `POST` resumes it instead of starting a new one.

The status shows the job state and, for every step, the state and the read, write, filter, skip and commit counts.

## Steps

| Step | Reads | Writes |
|---|---|---|
| `loadRedirects` | `ol_dump_redirects_latest.txt.gz` | Work and author redirects into `open_library_redirects`, chains flattened |
| `rankWorks` | `ol_dump_reading-log_latest.txt.gz`, `ol_dump_ratings_latest.txt.gz` | The top N work keys into `catalog_import_selection` |
| `importWorks` | `ol_dump_works_latest.txt.gz` | Upserts `books`, their author keys and their genres |
| `importAuthors` | `ol_dump_authors_latest.txt.gz` | Upserts every author a book references |
| `importEditions` | `ol_dump_editions_latest.txt.gz` | Upserts the editions of the selected works and their ISBNs, and lowers each book's first publication year to its earliest edition |

Popularity is the number of reading-log entries plus the number of ratings per work, after crediting redirected work keys to their target. Ties go to the lower Open Library number. Redirects are also applied to author references of works and to work references of editions.

Books reference their authors by Open Library key in `book_authors`, without a foreign key: works are imported before authors, and some referenced authors are missing from the authors dump or have no name. The API skips author keys that don't match an imported author.

Every upsert is keyed on the Open Library key, so re-running the job updates rows and keeps their IDs. The dumps are streamed and never stored. A failed step restarts from its last committed chunk of 500 records; finished steps are skipped. Executions that were still running when the app stopped are marked failed at startup, so the next `POST` resumes them.

## Genres

`importWorks` maps each work's Open Library subjects to the fixed genre list (ADR 0005) with the rules in `GenreMapper`. The raw subjects stay on the book as tags. Every run replaces a book's genres, so after changing the rules, re-run the import to reclassify the catalog.

On completion the job publishes a `CatalogImported` event.

## ISBNs

An Open Library edition can list several ISBNs in `isbn_13` and `isbn_10`. The import normalizes each one to ISBN-13 (ISBN-10s get the 978 prefix and a new check digit) and drops invalid ones.

- `edition_isbns` maps every normalized ISBN-13 to one edition. The ISBN is the primary key, so it is unique. `GET /api/v1/books/isbn/{isbn}` looks it up there (ADR 0013), so any of an edition's ISBNs finds it. Its response carries the looked-up ISBN as ISBN-13 in `isbn`, next to the `edition` and its `book`.
- `editions.isbn_13` keeps the edition's first valid ISBN, `isbn_13` entries before `isbn_10`, for display.
- When several editions list the same ISBN, the edition with the lower Open Library number keeps it, regardless of the order in which they are imported. Each run replaces an edition's ISBNs, so an ISBN an edition no longer lists is released. A released ISBN goes to another edition that lists it only when that edition is upserted after the release.
- Migration V7 filled `edition_isbns` from `editions.isbn_13` only. Re-run the import to make the other ISBNs of existing editions findable.

## On-demand import

When `GET /api/v1/books/isbn/{isbn}` finds no local edition, it asks Open Library through `OpenLibraryClient`: `/isbn/{isbn13}.json` for the edition, then its first work and the work's authors. Redirect records (`/type/redirect`) are followed for up to five hops. The work is stored as a book with source `ON_DEMAND`, gets genres like an imported one and publishes a `BookPersisted` event. If the work already exists, only the edition is added and a `BookUpdated` event is published instead. The edition always keeps the looked-up ISBN, even if Open Library lists it under another field.

`GET /api/v1/books/open-library/works/{workId}`, which opens a search fallback result, imports the same way starting from the work: the work and its authors are stored without an edition, and only a newly created book publishes `BookPersisted`.

- Open Library answers 404, or the edition has no usable work: the lookup is 404.
- Timeout, connection error, a 5xx or an unreadable body: 503 with problem type `open-library-unavailable`.
- A Resilience4j circuit breaker counts these failures. Once it is open, lookups get the 503 without calling Open Library until the wait duration has passed.

The client sends the configured User-Agent and doesn't call Open Library inside a database transaction. A later import run upserts the same keys, so an on-demand book that becomes popular stays one book; it keeps source `ON_DEMAND`.

| Property | Default | Purpose |
|---|---|---|
| `dogear.open-library.base-url` | `https://openlibrary.org` | Open Library API |
| `dogear.open-library.user-agent` | `dogear/1.0 (dogear@alexkuchar.com)` | Sent with every request |
| `dogear.open-library.connect-timeout` | `2s` | Connect timeout |
| `dogear.open-library.read-timeout` | `5s` | Read timeout |
| `dogear.open-library.circuit-breaker.sliding-window-size` | `10` | Calls the failure rate is computed over |
| `dogear.open-library.circuit-breaker.minimum-number-of-calls` | `5` | Calls before the breaker can open |
| `dogear.open-library.circuit-breaker.failure-rate-threshold` | `50` | Failure percentage that opens it |
| `dogear.open-library.circuit-breaker.wait-duration-in-open-state` | `30s` | How long it stays open |

## Configuration

| Property | Default | Purpose |
|---|---|---|
| `dogear.catalog.import.dump-base-url` | `https://openlibrary.org/data/` | Where the dump files live. Open Library redirects to archive.org; redirects are followed. |
| `dogear.catalog.import.top-works` | `20000` | How many works to import |
| `dogear.catalog.import.user-agent` | `dogear/1.0 (dogear@alexkuchar.com)` | Sent with every download |
| `dogear.catalog.import.connect-timeout` | `30s` | Connect timeout for downloads |

## Dump formats

Verified against the first lines of the 2026-11-30 dumps. All files are gzipped, UTF-8, tab-separated, one record per line.

| Dump | Columns |
|---|---|
| works, editions, authors, redirects | type, key, revision, last modified, JSON |
| ratings | work key, edition key or `\N`, rating 1–5, date (`YYYY-MM-DD`) |
| reading-log | work key, edition key or `\N`, shelf (`Want to Read`, `Currently Reading`, `Already Read`, `Stopped Reading`), date (`YYYY-MM-DD`) |

The record dumps are sorted by key, the ratings and reading-log dumps by date. Lines that don't have four columns or whose first column isn't a work key are skipped.

## Fixture

Tests, `./mvnw spring-boot:test-run` and the Compose stack use a small fixture in `server/src/test/resources/openlibrary/data/` with the same file names and formats. Tests and `test-run` serve it through WireMock, which redirects `/data/<file>` to an archive.org-style path like the real site does. Compose serves it with nginx (`openlibrary-dumps`) and sets `top-works` to 1000.

The fixture holds 1,099 works, the 1,100 that Open Library's search ranks highest by reading-log count minus one search hit that is an edition, with up to three editions each and their authors, as returned by the Open Library API. The ratings and reading-log lines are generated: the top 1,000 works get lines in proportion to their real counts, the other 99 get one line each, so with `top-works: 1000` exactly 1,000 works are imported.

To rebuild it, from `server/`, run `python3 scripts/openlibrary-fixture/fetch.py <cache-dir>`, then `python3 scripts/openlibrary-fixture/generate.py <cache-dir> src/test/resources/openlibrary/data`. The fetch is rate-limited to two requests a second and resumes from the cache.

Three redirects are made up to exercise redirect handling, using keys far above Open Library's current range:

- `/works/OL99999990W` redirects to one of the 99 less popular works, and `/works/OL99999991W` redirects to `/works/OL99999990W`. 600 reading-log lines on these keys push that work into the top 1,000. One of its editions references `/works/OL99999990W`.
- `/authors/OL99999992A` redirects to Robert Greene. *The 48 Laws of Power* references him through it.
