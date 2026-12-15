# 0018 – Domains and app links

**Status:** Accepted · 2026-12-09

## Decision
- **One product domain, `usedogear.com`,** registered at Cloudflare:

  | Host or address | Serves |
  |---|---|
  | `usedogear.com` | Website (ADR-0017) |
  | `api.usedogear.com` | API, still under `/api/v1`, Swagger UI and spec included |
  | `covers.usedogear.com` | Public R2 bucket (ADR-0006) |
  | `noreply@usedogear.com` | Account mail, with SPF, DKIM and DMARC |
  | `dogear@usedogear.com` | Open Library contact in the User-Agent, forwarded by Cloudflare Email Routing |

  The previous personal domain is no longer used by Dogear.
- **Universal Links and Android App Links:** `usedogear.com` serves `/.well-known/apple-app-site-association` and `/.well-known/assetlinks.json` for `com.usedogear.app`. Verify, reset, book and profile links open the app; without the app they land on the website.
- **Email verification by POST:** the verification link points to the website. The app (or the website's fallback page, after a click) posts the token to the API. Link scanners that follow GET links can no longer use up the token.
- **The mail link base** (`dogear.mail.link-base-url`) is `https://usedogear.com`.

## Alternatives
- **API under `usedogear.com/api` behind one host:** works, but couples web and API routing and deployments. Rejected.
- **Dropping the `/api/v1` prefix on the API host:** cosmetic, and touches every controller, test and doc. Rejected.
- **Custom URL scheme (`dogear://`):** not verified, can be claimed by any app and does nothing in a browser. Rejected. The share pages still use it for their "Open in Dogear" button only, because a link from `usedogear.com` to itself never opens the app; the shared links themselves stay on `https://usedogear.com`.
