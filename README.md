# Dogear

[![CI](https://github.com/alxkcr/dogear/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/alxkcr/dogear/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

An open-source REST API for readers: find any book even with a typo in the title, track where you are in it, review it, and get recommendations based on what you actually enjoyed. Built as a production-grade backend, from design decisions to tests to deployment.

- **Live API:** [dogear.alexkuchar.com/swagger-ui](https://dogear.alexkuchar.com/swagger-ui/index.html)
- **Status:** v1 nearly done, see the [roadmap](https://github.com/alxkcr/dogear/issues/1)

## Highlights

- **Modular monolith:** seven feature modules whose boundaries are verified in CI by Spring Modulith. They talk through public APIs and persisted events (transactional outbox), not shared tables.
- **Real-world data:** a restartable Spring Batch job ranks Open Library's multi-gigabyte dumps by popularity and imports the top 20,000 books; anything missing is imported on demand.
- **Search that forgives typos:** Elasticsearch with fuzzy, edge-n-gram and phonetic matching, umlaut folding and an Open Library fallback behind a circuit breaker.
- **Recommendations:** content-based, from what a reader finished and liked versus abandoned, with a cold start from favorite genres.
- **Security:** RS256 JWTs with rotating refresh tokens, Google and Apple sign-in, email verification, rate-limited auth endpoints and OWASP-based password rules. Secrets come from HashiCorp Vault.
- **Tested against real infrastructure:** API tests run the whole app against PostgreSQL, Elasticsearch, S3, Mailpit and Vault in Testcontainers; Open Library, Google and Apple are faked at the network level with WireMock.
- **Documented decisions:** every major choice has an [Architecture Decision Record](docs/adr/README.md) with the alternatives that were rejected.

## Stack

Java 25 · Spring Boot 4.2 · Spring Modulith · Spring Batch · Spring Security · PostgreSQL + Flyway · Elasticsearch · HashiCorp Vault · Cloudflare R2 (S3) · Resilience4j · JUnit 5 · Testcontainers · RestAssured · WireMock · Docker Compose · GitHub Actions

## Architecture

```mermaid
flowchart LR
    client[Mobile app / API client] --> caddy[Caddy<br/>TLS]
    caddy --> api
    subgraph api[Dogear API · Spring Boot]
        direction TB
        accounts
        catalog --> search
        catalog --> covers
        tracking
        reviews
        recommendations
    end
    api --> pg[(PostgreSQL<br/>source of truth)]
    api --> es[(Elasticsearch<br/>search index)]
    api --> r2[(Cloudflare R2<br/>covers)]
    api --> ol[Open Library<br/>dumps + API]
    api --> smtp[SMTP]
    vault[Vault] -. secrets .-> api
```

PostgreSQL is the source of truth; the search index is rebuilt from it ([ADR 0002](docs/adr/0002-postgres-source-of-truth.md)). Modules publish events such as `BookPersisted` or `ReviewPosted` that other modules react to ([ADR 0001](docs/adr/0001-modular-monolith.md)).

## Project structure

```
server/src/main/java/com/alexkuchar/dogear/
├── accounts/          registration, login, tokens, social sign-in, profiles
├── catalog/           books, editions, authors, genres, Open Library import
├── search/            fuzzy search and the Elasticsearch index
├── covers/            cover images on R2
├── tracking/          shelves, reading sessions and progress
├── reviews/           reviews, moderation, public profiles
├── recommendations/   content-based suggestions
└── shared/            error handling, job status
```

## Screenshots

<!-- SCREENSHOT: Swagger UI overview of the Dogear API (docs/images/swagger-ui.png) -->
<!-- SCREENSHOT: a fuzzy search for "tolkein" returning The Hobbit (docs/images/search.png) -->

_Screenshots to come: Swagger UI and a typo-tolerant search._

## Quick start

Requires Docker with Compose v2 and about 4 GB of memory for containers. Java is not needed.

```sh
git clone https://github.com/alxkcr/dogear.git && cd dogear/server
docker compose up -d --build --wait
```

Open Swagger UI at http://localhost:8080/swagger-ui/index.html. Logging in, importing the bundled 1,000-book sample and the first searches: [local setup](docs/local-setup.md#first-requests). Run the tests with `cd server && ./mvnw verify` (Java 25 and Docker). Building and testing the API: [server/README.md](server/README.md).

## Documentation

- [Docs index](docs/README.md): runbooks and feature guides
- [Architecture decisions](docs/adr/README.md)
- [Glossary](GLOSSARY.md)

## Credits

Book data and cover images come from [Open Library](https://openlibrary.org), a project of the Internet Archive. Covers are removed on request. See [attribution](docs/attribution.md).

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
Licensed under [Apache-2.0](LICENSE).
