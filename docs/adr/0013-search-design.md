# 0013 – Search design

**Status:** Accepted · 2026-12-05

## Decision
- **One index with a language-agnostic analysis chain:** standard tokenizer, lowercase, ASCII folding (so "Mädchen" matches "madchen"), an edge-n-gram subfield for search-as-you-type, and a phonetic subfield on author names (so "Tolkein" matches "Tolkien").
- **Search** (`GET /api/v1/books/search?q=&genre=&language=`) uses fuzzy multi-match over title and author, ranked by relevance with a small boost from average rating.
- **ISBN lookup** (`GET /api/v1/books/isbn/{isbn}`) never touches Elasticsearch. It is an exact Postgres lookup on the normalized ISBN-13.
- **Browsing** by author and by genre is paginated.
- **Open Library fallback:** a search with fewer than ~5 local hits appends live Open Library results (ADR 0003). A genre filter keeps the search local, because those results carry no Dogear genres.

## Alternatives
- **Per-language analyzers:** about double the index complexity for a mostly English catalog. Rejected.
