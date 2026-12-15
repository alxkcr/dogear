# 0017 – Astro companion website

**Status:** Accepted · 2026-12-09

## Decision
- **A companion site, not a web client:** a landing page with store badges, `/impressum` and `/privacy` as separate pages, fallback pages for email links, the app-link association files, and read-only share pages for books (`/books/{id}`) and public profiles (`/u/{id}`, by user ID, since display names are not unique) with Open Graph tags so shared links show a cover preview.
- **Astro** with the Node adapter: static pages where possible, server-rendered share and link pages, almost no client JavaScript. It reads the API server-side through `packages/api-client`, so no CORS setup is needed.
- **Styling** from `packages/design-tokens`, the same source as the app.
- **Languages:** English at the root, German under `/de/`. Only the landing page redirects by `Accept-Language`. The Impressum and privacy policy are written in German and translated.
- **Hosting:** a Node container built in CI, pushed to GHCR and run on the same Hetzner server behind Caddy (ADR-0011).

## Alternatives
- **Full web client with login and tracking:** a third full frontend to build and maintain. Deferred until after v1.
- **Next.js:** heavier runtime for what is mostly static content. Rejected.
- **Expo Router web output:** shares components with the app but gives weak control over HTML and Open Graph tags. Rejected.
- **Pages served by Spring:** mixes marketing and legal content into the API. Rejected.
