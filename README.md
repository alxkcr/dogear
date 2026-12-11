# Dogear

[![CI](https://github.com/alxkcr/dogear/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/alxkcr/dogear/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)

An open-source book tracker for readers: find any book even with a typo in the title, track where you are in it, review it, and get recommendations based on what you actually enjoyed. Built as a production-grade system, from design decisions to tests to deployment.

- **Status:** the REST API is feature-complete and waiting for its first deployment ([roadmap](https://github.com/alxkcr/dogear/issues/1)). A mobile app and a companion website are in progress ([roadmap](https://github.com/alxkcr/dogear/issues/65)).
- **Try it:** run the whole stack locally with one command, see [Quick start](#quick-start).

<!-- SCREENSHOT: Swagger UI overview of the Dogear API (docs/images/swagger-ui.png) -->
<!-- SCREENSHOT: a fuzzy search for "tolkein" returning The Hobbit (docs/images/search.png) -->

## Highlights

- **Modular monolith:** seven feature modules whose boundaries are verified in CI by Spring Modulith. They talk through public APIs and persisted events (transactional outbox), not shared tables.
- **Real-world data:** a restartable Spring Batch job ranks Open Library's multi-gigabyte dumps by popularity and imports the top 20,000 books; anything missing is imported on demand.
- **Search that forgives typos:** Elasticsearch with fuzzy, edge-n-gram and phonetic matching, umlaut folding and an Open Library fallback behind a circuit breaker.
- **Recommendations:** content-based, from what a reader finished and liked versus abandoned, with a cold start from favorite genres.
- **Security:** RS256 JWTs with rotating refresh tokens, Google and Apple sign-in, email verification, rate-limited auth endpoints and OWASP-based password rules. Secrets come from HashiCorp Vault.
- **Tested against real infrastructure:** API tests run the whole app against PostgreSQL, Elasticsearch, S3, Mailpit and Vault in Testcontainers; Open Library, Google and Apple are faked at the network level with WireMock. CI runs them in parallel shards.
- **One API contract:** the OpenAPI spec is committed, the build fails when the API drifts from it, and a typed TypeScript client is generated from it for the app and the website.
- **Documented decisions:** every major choice has an [Architecture Decision Record](docs/adr/README.md) with the alternatives that were rejected.

## Stack

**API:** Java 25 · Spring Boot 4.2 · Spring Modulith · Spring Batch · Spring Security · PostgreSQL + Flyway · Elasticsearch · HashiCorp Vault · Cloudflare R2 (S3) · Resilience4j

**Testing and delivery:** JUnit 5 · Testcontainers · RestAssured · WireMock · Docker Compose · Caddy · GitHub Actions

**Clients:** TypeScript · OpenAPI-generated client · Expo (mobile) · Astro (web)

## Architecture

```mermaid
flowchart LR
    client[Mobile app / website] --> caddy[Caddy<br/>TLS]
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

## Quick start

Requires Docker with Compose v2 and about 4 GB of memory for containers. Java is not needed.

```sh
git clone https://github.com/alxkcr/dogear.git && cd dogear/server
docker compose up -d --build --wait
```

Open Swagger UI at http://localhost:8080/swagger-ui/index.html. Logging in, importing the bundled 1,000-book sample and the first searches: [local setup](docs/local-setup.md#first-requests). Building and testing the API: [server/README.md](server/README.md).

## Project structure

```
dogear/
├── server/                 the REST API (Spring Boot), its Compose stack and Dockerfile
│   └── src/main/java/com/alexkuchar/dogear/
│       ├── accounts/          registration, login, tokens, social sign-in, profiles
│       ├── catalog/           books, editions, authors, genres, Open Library import
│       ├── search/            fuzzy search and the Elasticsearch index
│       ├── covers/            cover images on R2
│       ├── tracking/          shelves, reading sessions and progress
│       ├── reviews/           reviews, moderation, public profiles
│       ├── recommendations/   content-based suggestions
│       └── shared/            error handling, job status
├── web/                    Astro companion website: landing page in English and German
├── packages/api-client/    TypeScript client generated from openapi.json
├── packages/design-tokens/ colors, type and spacing shared by the app and the website
├── openapi.json            the committed API contract
└── docs/                   feature guides, runbooks and ADRs
```

## Documentation

- [Docs index](docs/README.md): feature guides and runbooks
- [Architecture decisions](docs/adr/README.md)
- [Glossary](GLOSSARY.md)

## Credits

Book data and cover images come from [Open Library](https://openlibrary.org), a project of the Internet Archive. Covers are removed on request. See [attribution](docs/attribution.md).

## License

[Apache-2.0](LICENSE)
