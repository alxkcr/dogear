# Architecture Decision Records

Each record captures one decision, the context that forced it, and the alternatives we rejected.

| # | Decision | Status |
|---|---|---|
| [0001](0001-modular-monolith.md) | Modular monolith with Spring Modulith | Accepted |
| [0002](0002-postgres-source-of-truth.md) | Postgres as source of truth, Elasticsearch as derived index | Accepted |
| [0003](0003-popularity-seeded-catalog.md) | Popularity-seeded catalog with on-demand Open Library import | Accepted |
| [0004](0004-work-edition-model.md) | Books are works; editions hang off them | Accepted |
| [0005](0005-curated-genres.md) | Curated genre taxonomy mapped from subjects | Accepted |
| [0006](0006-covers-on-r2.md) | Covers stored in Cloudflare R2, served from a public domain | Accepted |
| [0007](0007-authentication.md) | Own JWTs; social login via ID-token verification | Accepted |
| [0008](0008-page-based-progress.md) | Page-based reading progress in sessions | Accepted |
| [0009](0009-content-based-recommendations.md) | Content-based recommendations | Accepted |
| [0010](0010-vault-for-secrets.md) | HashiCorp Vault for secrets | Accepted |
| [0011](0011-deployment.md) | Docker Compose on a single Hetzner server | Accepted |
| [0012](0012-testing-strategy.md) | Testing strategy | Accepted |
| [0013](0013-search-design.md) | Search design | Accepted |
| [0014](0014-reviews-and-privacy.md) | Reviews, moderation and privacy | Accepted |
| [0015](0015-monorepo.md) | Monorepo for server, mobile and web | Accepted |
| [0016](0016-expo-mobile-app.md) | Expo for the mobile app | Accepted |
| [0017](0017-astro-web-companion.md) | Astro companion website | Accepted |
| [0018](0018-domains-and-app-links.md) | Domains and app links | Accepted |
| [0019](0019-sharded-ci.md) | One gated, sharded CI workflow | Accepted |
| [0020](0020-ui-quality.md) | UI quality and accessibility baseline | Accepted |
| [0021](0021-search-fallbacks-and-redis-cache.md) | Search source order and a Redis cache | Accepted |
