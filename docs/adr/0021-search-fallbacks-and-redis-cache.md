# 0021 – Search source order and a Redis cache

**Status:** Accepted · 2026-12-11 · amends 0002, 0003, 0011, 0012, 0013

## Context
Search asked Open Library in the same request whenever Elasticsearch found fewer than 5 Books. An uncached Open Library call (5 s read timeout) stalled search as you type, and search failed whenever Elasticsearch was down. Book details are read far more often than they change, and every read cost several Postgres queries.

## Decision
- **Source order:** Elasticsearch answers `GET /api/v1/books/search`. If it is unreachable or doesn't answer within `dogear.search.timeout` (1 s), Postgres answers instead, with `pg_trgm` word similarity (threshold 0.5) on titles and author names, the same filters and the same response shape. Search never waits for Open Library.
- **Open Library is a separate endpoint:** `GET /api/v1/books/search/open-library?q=&language=`, open to guests like search, asks Open Library only when the local search has no relevant hit. A hit is relevant when every word of the query matches its title or an author, allowing typos and unfinished words; in the Postgres fallback, any trigram match counts. Results carry `"source": "openlibrary"` and leave out works Dogear already has. The app calls it after a longer typing pause than the local search.
- **Redis cache:** book details by ID and ISBN lookups are read from Redis first and from Postgres on a miss, for 1 h. A `BookUpdated` or `BookPersisted` evicts the Book and its ISBN lookups, a completed catalog import clears both caches. Covers are not cached, so a stored or removed Cover shows at once. Open Library search results are cached for 10 min, keyed by the normalized query, so repeated keystrokes send one request. Values are typed JSON, never Java serialization.
- **Redis is optional:** Redis runs with a memory cap and `allkeys-lru`, no persistence and a password from Vault (`spring.data.redis.password`). Commands time out after 250 ms and fail at once while disconnected; a failing read or write is logged and the request goes to Postgres. The Redis health indicator is off, so neither health nor readiness fails because of Redis. A failed eviction stays in the event publication registry and is retried.

## Alternatives
- **Keep the inline Open Library fallback with a shorter timeout:** still a slow request whenever Open Library is slow, and still a call for every keystroke. Rejected.
- **Caffeine in-process cache:** no extra container, but lost on every deploy and can't be shared by a second instance. Rejected; Redis is cheap at this size.
- **Postgres full-text search as the fallback:** no typo tolerance. Rejected in favour of `pg_trgm`.
- **A raw Elasticsearch score cutoff for relevance:** BM25 scores depend on the query and the index, so a fixed number misfires. Rejected in favour of "every word matches".

## Consequences
Search keeps working without Elasticsearch, with weaker matching (no phonetic matching or accent folding). A cached Book can be up to 1 h stale if it changes without an event. Redis is one more container to run, but losing it costs only latency.
