# 0002 – Postgres as source of truth, Elasticsearch as derived index

**Status:** Accepted · 2026-12-05 · amended by 0021

## Context
We need relational integrity (users, shelves, reviews) and fuzzy full-text search.

## Decision
PostgreSQL owns all data; Flyway manages its schema. Elasticsearch holds a search index that can always be rebuilt from Postgres.
- **Incremental sync:** catalog changes publish application events, persisted by Spring Modulith's event publication registry in the same transaction (transactional outbox). A listener updates the index; failed deliveries are retried.
- **Full reindex:** a batch job rebuilds the index after every bulk import.

## Alternatives
- **Elasticsearch as primary store:** no transactions or constraints. Rejected.
- **Postgres full-text search only:** weaker fuzzy and phonetic matching. Rejected, since fuzzy search is a core requirement.

## Consequences
Search is eventually consistent (milliseconds to seconds). Losing the index is an inconvenience, not data loss: search falls back to Postgres trigram matching until it is back (ADR 0021).
