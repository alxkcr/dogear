# Impressum and attribution

The public deployment at `dogear.alexkuchar.com` is a German service, so it needs an Impressum (§ 5 DDG). Its book data and covers come from Open Library, which Dogear credits in the places listed below.

## Impressum

`GET /impressum` needs no login. It answers HTML for browsers and JSON for API clients (`Accept: application/json`), such as a future mobile app:

```json
{
  "operator": {
    "name": "…",
    "street": "…",
    "postalCode": "…",
    "city": "…",
    "country": "…",
    "email": "…",
    "phone": "…"
  },
  "attribution": { "name": "Open Library", "url": "https://openlibrary.org" }
}
```

The page also credits Open Library, says covers are removed on request and links the source code. Swagger UI links it from the API description.

### Operator details

The operator's details are configuration, never committed. The app refuses to start without them, so a deployment cannot go live without an Impressum.

| Property | Environment variable | Required |
|---|---|---|
| `dogear.operator.name` | `DOGEAR_OPERATOR_NAME` | yes |
| `dogear.operator.street` | `DOGEAR_OPERATOR_STREET` | yes |
| `dogear.operator.postal-code` | `DOGEAR_OPERATOR_POSTALCODE` | yes |
| `dogear.operator.city` | `DOGEAR_OPERATOR_CITY` | yes |
| `dogear.operator.country` | `DOGEAR_OPERATOR_COUNTRY` | yes |
| `dogear.operator.email` | `DOGEAR_OPERATOR_EMAIL` | yes, a valid address |
| `dogear.operator.phone` | `DOGEAR_OPERATOR_PHONE` | no; left out of the page when empty |

The details are public, not secret, so production sets them as environment variables like other non-secret values (see [vault.md](vault.md)). Writing them to `secret/dogear/app` in Vault works too. The address must be one where the operator can be served legal documents; a P.O. box is not enough.

The `local` profile (Docker Compose) and the tests use made-up placeholder details.

## Open Library attribution

Book data (Books, Editions, Authors, Subjects) comes from the [Open Library](https://openlibrary.org) dumps and API. The Internet Archive asserts no new copyright over the Open Library database. Cover images come from the Open Library Covers API, which asks for a courtesy link back to Open Library.

Dogear credits Open Library in:

- the Impressum page and its JSON (`attribution`)
- the OpenAPI description shown in Swagger UI
- the README

Book responses and search results carry no credit of their own, but each carries its `openLibraryKey` (for example `/works/OL27448W`), so clients can link it to `https://openlibrary.org{openLibraryKey}`. Requests to Open Library send the User-Agent `dogear/1.0 (dogear@alexkuchar.com)`.

Covers are removed on request: an admin takes a cover down with `DELETE /api/v1/admin/books/{bookId}/cover` (see [covers.md](covers.md#removing-a-cover)), and it is never fetched again.

Open Library's Covers API page asks public-facing pages to load covers from `covers.openlibrary.org`. Dogear serves its own copies from R2 instead (ADR 0006); whether to keep that, amend the ADR or ask Open Library is an open decision.
