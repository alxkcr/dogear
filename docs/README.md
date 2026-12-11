# Documentation

Start with the [glossary](../GLOSSARY.md) for the domain vocabulary and the [architecture decisions](adr/README.md) for why the system looks the way it does. The live API reference is Swagger UI at [api.usedogear.com/swagger-ui](https://api.usedogear.com/swagger-ui/index.html); locally it runs at `/swagger-ui/index.html`.

## Runbooks

| Page | Covers |
|---|---|
| [Local setup](local-setup.md) | Running the full stack with Docker Compose: services, ports, local credentials, troubleshooting |
| [Vault](vault.md) | Which secrets the app reads, profiles, and setting Vault up for production |
| [Backups](backups.md) | Nightly Postgres and Vault backups to R2, their setup and restoring them |
| [Catalog import](catalog-import.md#running-it) | Starting and watching the Open Library seed import |
| [Search reindex](search.md#reindexing) | Rebuilding the search index from Postgres |
| [Covers](covers.md#fetching) | Running the cover job and taking a cover down |
| [Open Library attribution](attribution.md) | How Dogear credits Open Library |
| [API contract](api-contract.md) | The committed OpenAPI spec, its checks, regenerating it and the typed client |
| [Mobile releases](mobile-releases.md) | Release tags, version and build numbers, store promotion, over-the-air updates and their setup |

## Features

| Page | Covers |
|---|---|
| [Catalog import](catalog-import.md) | Popularity ranking, dump formats, genres, ISBNs, on-demand import |
| [Search](search.md) | Fuzzy matching, Postgres fallback, Open Library search, live index updates |
| [Cache](cache.md) | Redis cache for book details and Open Library searches |
| [Covers](covers.md) | Where covers come from, storage, cover states |
| [Social login](social-login.md) | Google and Apple sign-in, linked identities, provider setup |
| [Shelf and reading sessions](shelf.md) | Shelf statuses, sessions, progress, the currently-reading payload |
| [Reviews](reviews.md) | Reviews, reporting, moderation, average ratings |
| [Public profiles](public-profiles.md) | What a public profile shows and hides |
| [Recommendations](recommendations.md) | Taste profile, similar-book query, cold start |

## Architecture decisions

| # | Decision |
|---|---|
| [0001](adr/0001-modular-monolith.md) | Modular monolith with Spring Modulith |
| [0002](adr/0002-postgres-source-of-truth.md) | Postgres as source of truth, Elasticsearch as derived index |
| [0003](adr/0003-popularity-seeded-catalog.md) | Popularity-seeded catalog with on-demand Open Library import |
| [0004](adr/0004-work-edition-model.md) | Books are works; editions hang off them |
| [0005](adr/0005-curated-genres.md) | Curated genre taxonomy mapped from subjects |
| [0006](adr/0006-covers-on-r2.md) | Covers stored in Cloudflare R2, served from a public domain |
| [0007](adr/0007-authentication.md) | Own JWTs; social login via ID-token verification |
| [0008](adr/0008-page-based-progress.md) | Page-based reading progress in sessions |
| [0009](adr/0009-content-based-recommendations.md) | Content-based recommendations |
| [0010](adr/0010-vault-for-secrets.md) | HashiCorp Vault for secrets |
| [0011](adr/0011-deployment.md) | Docker Compose on a single Hetzner server |
| [0012](adr/0012-testing-strategy.md) | Testing strategy |
| [0013](adr/0013-search-design.md) | Search design |
| [0014](adr/0014-reviews-and-privacy.md) | Reviews, moderation and privacy |

## For contributors and agents

- [Issue tracker](agents/issue-tracker.md): issues and specs live in GitHub Issues
- [Triage labels](agents/triage-labels.md)
- [Domain docs](agents/domain.md): how the glossary and ADRs are used
