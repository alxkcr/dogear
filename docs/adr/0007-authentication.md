# 0007 – Own JWTs; social login via ID-token verification

**Status:** Accepted · 2026-12-05

## Decision
- **Email and password:** BCrypt hashing. Login and registration are rate-limited.
- **Tokens:** 15-minute access JWTs signed by Dogear. 30-day refresh tokens stored in the database and rotated on every use, so they can be revoked.
- **Email verification and password reset** go through the operator's SMTP server (`noreply@alexkuchar.com`), with mails sent via the event outbox. Unverified users can log in and track books, but cannot review or make their profile public. Links expire after 24 hours.
- **Google and Apple:** the mobile app obtains a provider ID token natively and posts it to `POST /api/v1/auth/oauth/{google|apple}`. The API verifies signature (provider JWKS), issuer, audience (`com.alexkuchar.dogear` and Google client IDs) and expiry, then issues Dogear tokens. There is no redirect flow.
- **Account linking:** Google accounts with `email_verified` link automatically to an existing account with that email. Apple relay emails create a new account unless linked explicitly while logged in.
- **Apple requirements:** a server-to-server notification endpoint, and token revocation on account deletion.
- **Roles:** `USER` and `ADMIN`. The first admin is bootstrapped from configuration if none exists.
- **Deletion:** `DELETE /api/v1/me` hard-deletes the user and all their data, including reviews (GDPR Art. 17), recomputes affected ratings and revokes Apple tokens.

## Alternatives
- **Keycloak:** a heavy extra service that hides the interesting parts. Rejected.

## Consequences
Provider verification is tested against a WireMock-served JWKS.
