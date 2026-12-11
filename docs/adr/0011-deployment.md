# 0011 – Docker Compose on a single Hetzner server

**Status:** Accepted · 2026-12-05 · amended by 0021

## Decision
- **Pipeline:** GitHub Actions builds and tests (ADR-0019), pushes the API and website images to GHCR, then deploys over SSH with `docker compose pull && docker compose up -d`.
- **Stack:** Caddy handles TLS and reverse proxy for `api.usedogear.com` (API and Swagger UI) and `usedogear.com` (the Astro website container, ADR-0017), alongside Postgres, Elasticsearch, Redis (cache, ADR 0021) and Vault (domains in ADR-0018).
- **Operations:** Actuator health checks drive Compose health and readiness. Logs are structured JSON. A nightly `pg_dump` and Vault Raft snapshot go to R2, with 14-day retention.
- **Walking skeleton first:** M0 deploys a health endpoint so every later milestone ships live.

## Alternatives
- **Kubernetes or k3s:** unjustified for one node. Rejected.
- **PaaS:** Elasticsearch's memory needs make it expensive. Rejected.
