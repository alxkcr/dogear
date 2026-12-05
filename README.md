# Dogear

[![CI](https://github.com/alxkcr/dogear/actions/workflows/ci.yml/badge.svg)](https://github.com/alxkcr/dogear/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

An open-source REST API for tracking what you read, finding books, writing reviews and getting recommendations based on what you actually enjoyed. The catalog is seeded from [Open Library](https://openlibrary.org).

> **Status:** in active development. Accounts, the catalog import and genre browsing work today. Search, covers, reading tracking, reviews and recommendations are next. See the [roadmap](https://github.com/alxkcr/dogear/issues/1).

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

## Stack

Java 25 · Spring Boot 4.2 · Spring Modulith · Spring Batch · Spring Security · PostgreSQL + Flyway · Elasticsearch · HashiCorp Vault · Cloudflare R2 · Testcontainers · RestAssured · Docker Compose · GitHub Actions

## Quick start

Requires Java 25 and Docker.

```sh
./mvnw spring-boot:test-run
```

This starts the API on `http://localhost:8080` with a throwaway PostgreSQL container. Open `http://localhost:8080/swagger-ui/index.html` to try the API.

Run the tests with `./mvnw verify`.

For the full local stack (Postgres, Elasticsearch, S3, Mailpit and Vault), run `docker compose up -d --build --wait`. See [`docs/local-setup.md`](docs/local-setup.md).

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
- [Vault](docs/vault.md)

## License

[Apache-2.0](LICENSE)
