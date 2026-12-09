# 0007 – Own JWTs; social login via ID-token verification

**Status:** Accepted · 2026-12-05

## Decision
- **Email and password:** BCrypt hashing. Login and registration are rate-limited. Registration never reveals whether an email is taken: a new and an existing email get the same 200 response in the same time.
- **Tokens:** 15-minute access JWTs signed by Dogear with RS256 and a 2048-bit or larger RSA key pair; the private key lives in Vault (ADR-0010). Only RS256 tokens with Dogear's issuer, audience and an unexpired `exp` are accepted. 30-day refresh tokens stored in the database and rotated on every use, so they can be revoked.
- **Refresh tokens:** 256-bit random values; only their SHA-256 hash is stored. Each login starts a token family that ends 30 days after login; rotating a token does not extend it. Presenting an already-rotated token revokes the whole family. Logout revokes the family and answers 204 whether or not the token was valid.
- **Rate limiting:** login, registration, verification-email resends and password-reset requests are limited per client address and per normalized email in fixed windows; password-reset confirmations per client address and password changes per user, counted in memory per instance, with no extra library. Limits reset on restart and are not shared between instances, which is fine for a single-instance deployment (ADR-0011). Exceeding a limit returns 429 with `Retry-After`. The client address comes from `X-Forwarded-For` only when the request arrives from an internal proxy such as Caddy.
- **Email verification and password reset** go through the operator's SMTP server (`noreply@usedogear.com`, ADR-0018), with mails sent via the event outbox. Unverified users can log in and track books, but cannot review or make their profile public. Links point to the website, which opens the app (ADR-0018); the verification token is redeemed by POST, so link scanners cannot use it up. Links expire after 24 hours.
- **Password reset and change:** a reset request answers the same for known and unknown emails. Reset links are single-use and stored hashed. Changing the password needs the current one. Both apply the registration password policy, revoke every refresh token of the user and send a notice email.
- **Google and Apple:** the mobile app obtains a provider ID token natively and posts it to `POST /api/v1/auth/oauth/{google|apple}`. The API verifies signature (provider JWKS), issuer, audience (`com.usedogear.app` and Google client IDs) and expiry, then issues Dogear tokens. There is no redirect flow.
- **Account linking:** provider identities (Google, or Apple with a real address) with `email_verified` link automatically to an existing account with that email. If that account's own email was never verified, linking verifies it, removes its password and revokes its refresh tokens, because whoever registered it never proved they own the address. Google and Apple sign-in share one rate limit per client address. Apple relay emails create a new account unless linked explicitly while logged in. Logged-in users list, link and unlink identities; unlinking the last way to sign in (no password, one identity) is rejected.
- **Apple requirements:** the authorization code is redeemed at sign-in for the Apple refresh token, stored on the linked identity in plain text because revocation needs it. Discarded tokens (replaced, unlinked) are revoked through the event outbox. A server-to-server notification endpoint verifies Apple's signed payload against Apple's JWKS and handles consent revocation (sign out), Apple account deletion (unlink, or delete an account with no other sign-in) and relay forwarding changes (stop or resume mail); token revocation on account deletion.
- **Roles:** `USER` and `ADMIN`. The first admin is bootstrapped from configuration if none exists.
- **Deletion:** `DELETE /api/v1/me` hard-deletes the user and all their data, including reviews (GDPR Art. 17), recomputes affected ratings and revokes Apple tokens. Accounts publishes a user-deleted event and each module deletes its own data. Access tokens are accepted only while their account exists, so deletion takes effect at once.

## Alternatives
- **Keycloak:** a heavy extra service that hides the interesting parts. Rejected.

## Consequences
Provider verification is tested against a WireMock-served JWKS.
