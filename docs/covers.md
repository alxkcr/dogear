# Covers

Books carry medium and large cover images, stored in an S3-compatible bucket and served from a public domain (ADR 0006). The `covers` module fetches them from the Open Library Covers API, stores them and tells the catalog which Books have one.

## In Book responses

`GET /api/v1/books/{id}`, the ISBN lookup and the genre and author lists include a `cover` object:

```json
"cover": {
  "medium": "https://dogear-covers.alexkuchar.com/8231856-M.jpg",
  "large": "https://dogear-covers.alexkuchar.com/8231856-L.jpg"
}
```

`cover` is `null` while a Book has no stored cover: it has no cover ID, the job has not reached it yet, Open Library has no image for it, or an admin removed it. Clients show a placeholder then.

## Where covers come from

A Book's cover is the first cover ID of its Open Library work. Both sizes are fetched by ID from `{source-base-url}/b/id/{coverId}-M.jpg?default=false` and `-L.jpg`, and stored under the deterministic keys `{coverId}-M.jpg` and `{coverId}-L.jpg` with `Cache-Control: public, max-age=31536000, immutable`.

All requests to the Covers API, from the job and from on-demand imports, share one throttle: at most one request per `fetch-interval` (default 1 s). They send the User-Agent `dogear/1.0 (dogear@alexkuchar.com)`.

Each Book's cover state is kept in the `covers` table, owned by the `covers` module (no foreign key into the catalog):

| Status | Meaning |
|---|---|
| `STORED` | Both images are in the bucket; responses link to them |
| `MISSING` | The Covers API answered `404`; not asked again |
| `REMOVED` | Removed by an admin; never fetched again |

A Book without a row has not been tried yet. Network errors and other answers leave no row, so the next run tries again. A Book whose medium image exists but whose large one answers `404` counts as `MISSING`.

## Fetching

- **On-demand imports:** a Book persisted from Open Library (`BookPersisted`) gets its cover fetched in the background right away. A failed fetch is retried with the other failed events.
- **The cover job** fills in covers for all Books without a cover row, in Book ID order. Seeding 20,000 Books takes about 11 hours (two requests per Book).

```sh
curl -X POST -H "Authorization: Bearer $ADMIN_TOKEN" "http://localhost:8080/api/v1/admin/cover-fetch?limit=50"
```

`limit` is optional and caps how many Books this run tries, for a trial run. The endpoint answers `202` with the job execution and its `Location`; a second start while one runs answers `409` (`cover-fetch-running`). Poll `GET /api/v1/admin/jobs/{id}`. Its `fetchCovers` step reports:

| Count | Meaning |
|---|---|
| `readCount` | Books tried |
| `writeCount` | Books now `STORED` (a cover already in the bucket is recorded without a download) |
| `filterCount` | Books now `MISSING`, or `REMOVED` because their cover ID was taken down for another Book |
| `skipCount` | Books whose fetch failed; tried again on the next run |

Each Book commits on its own, so a crash loses at most the Book in progress.

Running the job again is safe: it picks up only Books without a cover row.

## Removing a cover

```sh
curl -X DELETE -H "Authorization: Bearer $ADMIN_TOKEN" http://localhost:8080/api/v1/admin/books/{bookId}/cover
```

Answers `204`, deletes both images from the bucket and marks the cover `REMOVED`, so neither the job nor an on-demand import fetches it again. The takedown applies to the cover ID: other Books with the same cover lose it too. Recording a fetched cover and removing one take a Postgres advisory lock on the cover ID, so a fetch that is running while the cover is removed deletes what it just uploaded. Unknown Books answer `404`. Use it for takedown requests. Cloudflare may keep serving a removed image from its cache until it expires or is purged in the dashboard.

## Configuration

| Property | Default | Notes |
|---|---|---|
| `dogear.covers.public-base-url` | `http://localhost:9000/dogear-covers` | `https://dogear-covers.alexkuchar.com` in the `prod` profile |
| `dogear.covers.storage.endpoint` | `http://localhost:9000` | S3 endpoint; `http://silo:9000` in Compose, `https://<account-id>.r2.cloudflarestorage.com` for R2 |
| `dogear.covers.storage.bucket` | `dogear-covers` | |
| `dogear.covers.storage.region` | `auto` | R2 expects `auto` |
| `dogear.covers.storage.access-key`, `dogear.covers.storage.secret-key` | none | From Vault (see [vault.md](vault.md)) |
| `dogear.covers.storage.path-style` | `true` | Path-style requests work with R2 and silo |
| `dogear.covers.storage.initialize-bucket` | `false` | Creates the bucket and makes its objects publicly readable at startup; `true` in the `local` profile |
| `dogear.covers.source-base-url` | `https://covers.openlibrary.org` | |
| `dogear.covers.fetch-interval` | `1s` | Minimum time between two Covers API requests |
| `dogear.covers.connect-timeout`, `dogear.covers.read-timeout` | `5s`, `30s` | |

### Production (Cloudflare R2)

1. Create the bucket `dogear-covers` and connect the custom domain `dogear-covers.alexkuchar.com` to it, which makes it publicly readable.
2. Create an R2 API token with *Object Read & Write* on that bucket only.
3. Write its keys to Vault: `vault kv patch secret/dogear/app dogear.covers.storage.access-key=... dogear.covers.storage.secret-key=...`
4. Set `DOGEAR_COVERS_STORAGE_ENDPOINT=https://<account-id>.r2.cloudflarestorage.com` for the app.
5. Start the cover job after the catalog import, optionally with a small `limit` first.

## Tests

`CoversApiTest` runs the job against a WireMock Covers API and the Testcontainers silo bucket: it downloads stored covers through their public URLs, checks the request spacing of the throttle, skips covers already in the bucket or known to be missing, retries failed fetches and removes a cover. `IsbnFallbackApiTest` checks that an on-demand import gets its cover.
