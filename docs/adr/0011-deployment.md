# 0011 – Docker Compose on a single Hetzner server

**Status:** Accepted · 2026-12-05

## Decision
- **Pipeline:** GitHub Actions builds and tests, pushes the image to GHCR, then deploys over SSH with `docker compose pull && docker compose up -d`.
- **Stack:** Caddy handles TLS and reverse proxy for `dogear.alexkuchar.com` (API and Swagger UI), alongside Postgres, Elasticsearch and Vault.
- **Operations:** Actuator health checks drive Compose health and readiness. Logs are structured JSON. A nightly `pg_dump` and Vault Raft snapshot go to R2, with 14-day retention.
- **Walking skeleton first:** M0 deploys a health endpoint so every later milestone ships live.

## Alternatives
- **Kubernetes or k3s:** unjustified for one node. Rejected.
- **PaaS:** Elasticsearch's memory needs make it expensive. Rejected.
