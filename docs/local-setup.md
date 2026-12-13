# Local setup

`docker compose up` in `server/` runs the API with everything it needs. No Open Library dumps are downloaded. Every command on this page runs from `server/`.

## Requirements

- Docker with Compose v2 and at least 4 GB of memory for containers
- Java 25 only if you build or test outside Docker

## Start and stop

```sh
cd server
docker compose up -d --build --wait   # build the image, start everything, wait until healthy
docker compose ps                     # every service should report "healthy"
docker compose down                   # stop, keep data
docker compose down -v                # stop and delete all data volumes
```

The app starts only after every dependency reports healthy and the Vault seed has finished.

## First requests

Log in as the local admin, import the bundled 1,000-book Open Library sample and browse it:

```sh
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"admin@dogear.local","password":"shelf-lantern-quietly-47"}' | jq -r .accessToken)

curl -i -X POST -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/admin/catalog-import
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/admin/jobs/<id>   # id from the Location header

curl "http://localhost:8080/api/v1/books/search?q=tolkein"
curl "http://localhost:8080/api/v1/genres/FANTASY/books?size=5"
```

Search and the catalog need no login. The search index is rebuilt when the import finishes. To try it as a reader, register in Swagger UI and open the verification email in Mailpit (see [Mail](#mail)).

## Services

| Service | Image | Host port | Purpose | Health check |
|---|---|---|---|---|
| `app` | built from `server/Dockerfile` | 8080 | Dogear API, Swagger UI at `/swagger-ui/index.html` | `GET /actuator/health` |
| `postgres` | `postgres:18.7-alpine` | 5432 | Source of truth (ADR 0002) | `pg_isready` |
| `elasticsearch` | built from `server/docker/elasticsearch/Dockerfile`: `elasticsearch:9.5.6` with the `analysis-phonetic` plugin | 9200 | Search index (ADR 0013), single node, security off | cluster health yellow or better |
| `redis` | `redis:8.12.2-alpine` | 6379 | Cache for book details and Open Library searches (ADR 0021), config from `server/deploy/redis/redis.conf` | `redis-cli ping` |
| `silo` | `pgsty/silo:RELEASE.2026-11-12T00-00-00Z` | 9000 (S3), 9001 (console) | S3 stand-in for Cloudflare R2 (ADR 0006) | `GET /minio/health/live` |
| `mailpit` | `axllent/mailpit:v1.34.1` | 1025 (SMTP), 8025 (web UI) | Catches outgoing mail, such as verification emails | `mailpit readyz` |
| `vault` | `hashicorp/vault:2.2.2` | 8200 | Vault in dev mode (ADR 0010) | `vault status` |
| `vault-seed` | `hashicorp/vault:2.2.2` | – | One-shot job that runs `server/scripts/vault-seed.sh` | exits 0 |

Ports are bound to `127.0.0.1` only. Every image is pinned to an exact version; bump them on purpose, not by accident.

## Local credentials

These values are for local development only.

| What | Value |
|---|---|
| Postgres database, user, password | `dogear` / `dogear` / `dogear` |
| Silo access key, secret key | `dogear` / `dogear-local-secret` |
| Vault root token | `dogear-dev-root` |
| Admin email, password | `admin@dogear.local` / `shelf-lantern-quietly-47` |

## Mail

The app sends mail, such as verification emails, to Mailpit. Open http://localhost:8025 to read it. Links in those emails point at the website on `http://localhost:4321`, set by `DOGEAR_MAIL_LINK_BASE_URL` in `server/compose.yaml`. Start it with `DOGEAR_API_URL=http://localhost:8080 npm run dev` in `web/` ([website README](../web/README.md)) and confirm on the page that opens. Without the website, post the token from the link yourself: `curl -X POST http://localhost:8080/api/v1/auth/verify-email -H 'Content-Type: application/json' -d '{"token":"…"}'`.

## Vault

Dev-mode Vault keeps everything in memory, so it is empty after every restart. `vault-seed` writes the local database and silo credentials, the access-token key pair and the admin password to the KV v2 path `secret/dogear/app` on every `docker compose up`. The path sits under `secret/dogear/`, which is what the app's read-only policy covers in production (ADR 0010).

The app runs with the `local` profile, which reads `secret/dogear/app` with the dev root token. Only values that are not secret, such as the datasource URL and the admin email, come from environment variables in `server/compose.yaml`. See [`vault.md`](vault.md) for profiles, readiness and the production AppRole setup.

To reseed a running Vault, then restart the app so it reads the new values:

```sh
docker compose run --rm vault-seed
docker compose restart app
```

Read the secrets back with:

```sh
docker compose exec -e VAULT_TOKEN=dogear-dev-root vault vault kv get secret/dogear/app
```

## Access-token keys

Access tokens are signed with an RSA key pair (ADR 0007). On its first run `vault-seed` generates a 3072-bit pair into the `app-keys` volume and writes it to Vault on every run. Later runs reuse the pair, so issued tokens stay valid across restarts even though dev-mode Vault forgets everything. `docker compose down -v` deletes the pair; the next `up` generates a new one.

## Docker image

`server/Dockerfile` has two stages. The first builds the jar with the Maven wrapper on the Temurin 25 JDK and extracts Spring Boot's layers. The second copies those layers onto the Temurin 25 JRE on Alpine and runs as a non-root user. Dependencies sit in their own layer, so code-only changes rebuild quickly.

## S3 with `pgsty/silo`

Local development and tests use [`pgsty/silo`](https://github.com/pgsty/silo), a maintained MinIO fork with the same S3 API, in place of Cloudflare R2 (see ADR 0006 for why).

Testcontainers' MinIO module accepts the pinned silo image when it is declared as a compatible substitute:

```java
new MinIOContainer(DockerImageName.parse("pgsty/silo:RELEASE.2026-11-12T00-00-00Z")
        .asCompatibleSubstituteFor("minio/minio"));
```

`SiloCompatibilityApiTest` verifies this with the AWS SDK v2: it starts the container, creates a bucket, uploads an object and reads it back with its content type. A manual check when the tag was pinned showed that without `asCompatibleSubstituteFor`, Testcontainers refuses to start the image with "Failed to verify that image 'pgsty/silo:…' is a compatible substitute for 'minio/minio'".

In Compose the app uses the bucket `dogear-covers` on silo. The `local` profile creates it at startup and makes its objects publicly readable, so cover URLs such as `http://localhost:9000/dogear-covers/8231856-M.jpg` open in a browser. The API test suite does the same on its own Testcontainers silo. See [covers.md](covers.md).

The silo image reads MinIO's `MINIO_*` environment variables and its entrypoint accepts the `minio` and `server` commands, which is why Testcontainers' MinIO module works with it.

## Troubleshooting

- **`password authentication failed for user "dogear"`:** Postgres found an existing `dogear_postgres-data` volume, created with other credentials, and skipped initialization. Remove it with `docker compose down -v`, or start the stack under another project name with `docker compose -p <name> up`.
- **Elasticsearch exits right after starting:** give Docker more memory. The node runs with a 512 MB heap.

## Running the app without Docker Compose

`cd server && ./mvnw spring-boot:test-run` starts the API with a throwaway Postgres container from Testcontainers, without the rest of the stack.
