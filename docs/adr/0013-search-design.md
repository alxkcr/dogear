# 0013 – Search design

**Status:** Accepted · 2026-12-05 · amended by 0021

## Decision
- **One index with a language-agnostic analysis chain:** standard tokenizer, lowercase, ASCII folding (so "Mädchen" matches "madchen"), an edge-n-gram subfield for search-as-you-type, and a phonetic subfield on author names (so "Tolkein" matches "Tolkien").
- **Search** (`GET /api/v1/books/search?q=&genre=&language=`) uses fuzzy multi-match over title and author, ranked by relevance with a small boost from average rating.
- **ISBN lookup** (`GET /api/v1/books/isbn/{isbn}`) never touches Elasticsearch. It is an exact Postgres lookup on the normalized ISBN-13.
- **Browsing** by author and by genre is paginated.
- **Postgres fallback:** when Elasticsearch is unreachable or slow, Postgres answers with `pg_trgm` matching on titles and author names (ADR 0021).
- **Open Library search:** a separate endpoint asks Open Library only when the local search has no relevant hit; search itself never waits for it (ADR 0021).

## Alternatives
- **Per-language analyzers:** about double the index complexity for a mostly English catalog. Rejected.
