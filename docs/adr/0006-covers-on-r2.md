# 0006 – Covers stored in Cloudflare R2, served from a public domain

**Status:** Accepted · 2026-12-05

## Context
Covers are needed for lists and detail pages. Open Library's Covers API is meant for display, not bulk mirroring. MinIO's community edition has been source-only and maintenance-only since late 2025.

## Decision
- Store **medium and large** covers in **Cloudflare R2** through the S3 API (AWS SDK v2), so the code works with any S3-compatible store.
- A background job fetches covers **by cover ID at ≤ 1 request/second** for the 20,000 seed works (~11 hours, once) and for on-demand imports.
- The bucket is public behind `covers.usedogear.com` (ADR-0018) (a first-level subdomain, so Cloudflare's free certificate covers it). The API returns plain cover URLs.
- Covers are attributed to Open Library. Takedown requests are honored; an Impressum page is provided.

## Alternatives
- **Presigned URLs:** extra signing work per cover for non-secret data. Rejected.
- **Hetzner Object Storage:** viable, but R2's free egress and CDN fit public images better.
- **Self-hosted Garage or SeaweedFS:** operational burden with no portfolio value. Rejected.

- Local development and tests use `pgsty/silo`, a maintained MinIO fork, with a pinned tag.

## Consequences
~2–3 GB of covers fits R2's free tier. Covers load from Cloudflare's edge without touching the API.
