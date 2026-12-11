# 0003 – Popularity-seeded catalog with on-demand Open Library import

**Status:** Accepted · 2026-12-05 · amended by 0021

## Context
A useful catalog needs real books. Open Library publishes monthly CC0 dumps (~12 GB compressed for works, editions and authors), but most records lack ISBNs, covers or descriptions.

## Decision
- **Seed:** rank works by Open Library's reading-log and ratings dumps (`ol_dump_reading-log_latest.txt.gz`, `ol_dump_ratings_latest.txt.gz`), then read the matching works, editions and authors from `ol_dump_{works,editions,authors}_latest.txt.gz`, and import the top **20,000** with a restartable, idempotent Spring Batch job (upserts keyed on Open Library IDs), started manually after each new dump.
- **On demand:** an ISBN miss fetches the edition from Open Library. A separate Open Library search, asked only when the local search has no relevant hit, returns works Dogear doesn't have, flagged `"source": "openlibrary"` and cached briefly in Redis (ADR 0021); such a book is persisted only when a user opens or shelves it.
- **Politeness and resilience:** requests identify as `dogear/1.0 (dogear@usedogear.com)` (ADR-0018), use short timeouts and a Resilience4j circuit breaker. When Open Library is down, the Open Library search answers no results and local search is unaffected.
- **Dev and CI** use a ~1,000-book fixture committed to the repo.

## Alternatives
- **Full dump import:** tens of millions of low-quality records and hundreds of GB of covers. Rejected.
- **NYT Books API:** needs a key, US-only, poor overlap with Open Library IDs. Rejected.
- **On demand only:** empty catalog and nothing to recommend from. Rejected.

## Consequences
The catalog stays small and clean but grows with real usage. The external dependency is contained behind one client.
