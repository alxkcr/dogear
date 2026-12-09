# Dogear

[![CI](https://github.com/alxkcr/dogear/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/alxkcr/dogear/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

An open-source REST API for tracking what you read, finding books, writing reviews and getting recommendations based on what you actually enjoyed. The catalog is seeded from [Open Library](https://openlibrary.org).

> **Status:** in active development. Accounts, the catalog import and genre browsing work today. Search, covers, reading tracking, reviews and recommendations are next. See the [roadmap](https://github.com/alxkcr/dogear/issues/1).

## Stack

- **Language & framework:** Java 25, Spring Boot 4.2, Spring Modulith
- **Data:** PostgreSQL with Flyway migrations, Elasticsearch
- **Batch & integration:** Spring Batch, Open Library dumps and API
- **Security:** Spring Security, RS256 JWTs, HashiCorp Vault
- **Storage:** Cloudflare R2 (S3 API)
- **Testing:** JUnit 5, Testcontainers, RestAssured, JaCoCo
- **Delivery:** Docker Compose, GitHub Actions

## Highlights

- **Modular monolith:** seven feature modules with boundaries enforced in CI by Spring Modulith. They talk through events, not shared tables.
- **Real-world data:** a resumable Spring Batch job imports the most popular works from Open Library's multi-gigabyte dumps.
- **Security:** RS256 JWTs with rotating refresh tokens, rate-limited auth endpoints, email verification and OWASP-based password rules. Secrets come from HashiCorp Vault.
- **Tested against real infrastructure:** integration tests run on Testcontainers (PostgreSQL, S3, Vault), not mocks.
- **Documented decisions:** every major choice has an [Architecture Decision Record](docs/adr/README.md) with the alternatives that were rejected.

## Architecture

```mermaid
flowchart LR
    client[Client] --> api[Dogear API<br/>Spring Boot]
    subgraph api_modules[Modules]
        accounts & catalog & search & covers
        tracking & reviews & recommendations
    end
    api --- api_modules
    api_modules --> pg[(PostgreSQL<br/>source of truth)]
    api_modules --> es[(Elasticsearch<br/>search index)]
    api_modules --> r2[(Cloudflare R2<br/>covers)]
    api_modules --> ol[Open Library]
    vault[Vault] -. secrets .-> api
```

## Getting started

### 1. Start the stack

Requires Docker with Compose v2 and about 4 GB of memory for containers. Java is not needed: the image builds inside Docker.

```sh
git clone https://github.com/alxkcr/dogear.git
cd dogear
docker compose up -d --build --wait
```

This builds the API image and starts it once every dependency is healthy:

| Service | URL |
|---|---|
| Dogear API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| Mailpit (verification emails) | http://localhost:8025 |
| Silo console (S3) | http://localhost:9001 |
| Vault | http://localhost:8200 |

PostgreSQL, Elasticsearch and a local copy of the Open Library test dumps run alongside. Vault is seeded with local credentials and a fresh signing key on every start.

### 2. Log in as the admin

A local admin account is created on startup (`admin@dogear.local` / `shelf-lantern-quietly-47`, local only).

```sh
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@dogear.local","password":"shelf-lantern-quietly-47"}' | jq -r .accessToken)
```

### 3. Import the catalog

The local stack imports from a small bundled Open Library fixture, so nothing large is downloaded.

```sh
curl -i -X POST -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/admin/catalog-import
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/admin/jobs/<id>   # id from the Location header
```

### 4. Browse books

```sh
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/genres
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/v1/genres/FANTASY/books?size=5"
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/v1/books/search?q=tolkein"
```

Or register your own account in Swagger UI and open the verification email in Mailpit.

### 5. Stop

```sh
docker compose down      # keep data
docker compose down -v   # delete all data
```

Ports, credentials and troubleshooting: [`docs/local-setup.md`](docs/local-setup.md).

### Quick start without the full stack

With Java 25 and Docker installed, `./mvnw spring-boot:test-run` starts only the API with a throwaway PostgreSQL container from Testcontainers. Run the tests with `./mvnw verify`.

## Project structure

```
src/main/java/com/alexkuchar/dogear/
├── accounts/          registration, login, tokens, email verification
├── catalog/           books, editions, authors, genres, Open Library import
├── search/            full-text search
├── covers/            cover images on R2
├── tracking/          shelves and reading progress
├── reviews/           reviews and moderation
├── recommendations/   content-based suggestions
└── shared/            error handling, job status
```

## Docs

- [Architecture decisions](docs/adr/README.md)
- [Local setup](docs/local-setup.md)
- [Catalog import](docs/catalog-import.md)
- [Search](docs/search.md)
- [Reviews](docs/reviews.md)
- [Public profiles](docs/public-profiles.md)
- [Recommendations](docs/recommendations.md)
- [Shelf and reading sessions](docs/shelf.md)
- [Covers](docs/covers.md)
- [Social login](docs/social-login.md)
- [Account deletion](docs/account-deletion.md)
- [Vault](docs/vault.md)

## License

[Apache-2.0](LICENSE)
