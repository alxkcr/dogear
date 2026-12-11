# Cache

Redis caches the most read catalog data, so popular Books are served without a Postgres round trip (ADR 0021). Postgres stays the source of truth; Redis can be emptied or lost at any time.

## What is cached

| Cache | Key | Value | Time to live | Cleared |
|---|---|---|---|---|
| `books` | Book ID | Book details for `GET /api/v1/books/{id}`, without the Cover | `dogear.cache.time-to-live.books` (1 h) | on `BookUpdated` and `BookPersisted` for that Book, and after every catalog import |
| `isbns` | ISBN-13 | The Edition and its Book ID for `GET /api/v1/books/isbn/{isbn}` | same as `books` | on `BookUpdated` and `BookPersisted` for every ISBN the Book has, and after every catalog import |
| `open-library-search` | language, limit and normalized query | Open Library search results, before Books Dogear has are left out | `dogear.cache.time-to-live.open-library-search` (10 min) | only by expiry |

`GET /api/v1/books/open-library/works/{id}` looks up the Book ID by key and then reads the `books` cache. The Cover is read from Postgres on every request, so a newly stored or removed Cover shows at once. Misses and failed Open Library searches are not cached. Values are stored as JSON of one known type per cache, never as Java serialized objects.

Eviction runs after the commit that published the event. A failed eviction stays in the event publication registry and is retried with the other failed events (`dogear.events.retry-interval`). Clearing scans keys in batches of 1,000 instead of using `KEYS`.

## When Redis is down

Redis commands time out after 250 ms (`spring.data.redis.timeout`, `spring.data.redis.connect-timeout`) and are rejected at once while the client is disconnected. A failing cache read or write is logged as a warning and the request is answered from Postgres. The Redis health indicator is off, so `/actuator/health` and readiness stay `UP`.

## Local

Compose runs `redis:8.12.2-alpine` with `server/deploy/redis/redis.conf` and the password `dogear-local-redis`, which the Vault seed also writes as `spring.data.redis.password`. The API tests start Redis with Testcontainers, capped at 64 MB with `allkeys-lru`, and clear all caches before each test.

## Production

`server/deploy/redis/redis.conf` caps memory at 256 MB, evicts with `allkeys-lru` and turns persistence off. Generate a password, write it to Vault as `spring.data.redis.password` (see [Vault](vault.md)) and pass the same value to Redis as a Compose secret, so it stays out of the Compose file and `.env`:

```yaml
services:
  redis:
    image: redis:8.12.2-alpine
    command: ["sh", "-c", "exec redis-server /usr/local/etc/redis/redis.conf --requirepass \"$$(cat /run/secrets/redis-password)\""]
    volumes:
      - ./deploy/redis/redis.conf:/usr/local/etc/redis/redis.conf:ro
    secrets:
      - redis-password
    healthcheck:
      test: ["CMD-SHELL", "redis-cli --no-auth-warning -a \"$$(cat /run/secrets/redis-password)\" ping | grep -q PONG"]
      interval: 10s
      timeout: 3s
      retries: 5

  app:
    environment:
      SPRING_DATA_REDIS_HOST: redis

secrets:
  redis-password:
    file: ./secrets/redis-password
```

Redis needs no published port; the app reaches it on the Compose network. The app starts without Redis, so it doesn't need a `depends_on` entry.
