# Open Library attribution

Book data (Books, Editions, Authors, Subjects) comes from the [Open Library](https://openlibrary.org) dumps and API. The Internet Archive asserts no new copyright over the Open Library database. Cover images come from the Open Library Covers API, which asks for a courtesy link back to Open Library.

Dogear credits Open Library in:

- the OpenAPI description shown in Swagger UI
- the README

Book responses and search results carry no credit of their own, but each carries its `openLibraryKey` (for example `/works/OL27448W`), so clients can link it to `https://openlibrary.org{openLibraryKey}`. Requests to Open Library send the User-Agent `dogear/1.0 (dogear@alexkuchar.com)`.

Covers are removed on request: an admin takes a cover down with `DELETE /api/v1/admin/books/{bookId}/cover` (see [covers.md](covers.md#removing-a-cover)), and it is never fetched again.

Open Library's Covers API page asks public-facing pages to load covers from `covers.openlibrary.org`. Dogear serves its own copies from R2 instead (ADR 0006); whether to keep that, amend the ADR or ask Open Library is an open decision.
