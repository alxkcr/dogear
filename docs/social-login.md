# Social login

The mobile app signs the user in with Google natively and posts the Google ID token to Dogear, which verifies it and answers with its own token pair (ADR 0007). There is no redirect flow.

## Endpoint

`POST /api/v1/auth/oauth/google` with `{"idToken": "<Google ID token>"}`. A success returns the same body as `POST /api/v1/auth/login`.

| Response | When |
|---|---|
| 200 token pair | The token is valid |
| 401 `invalid-id-token` | Bad signature, wrong issuer or audience, expired, or malformed; also when Google's signing keys cannot be fetched |
| 403 `unverified-provider-email` | A new identity whose Google email is missing or not verified |
| 429 `too-many-requests` | More than 50 attempts per client address in 15 minutes |

## Verification

The token must be an RS256 JWT signed by a key from Google's JWKS, with issuer `https://accounts.google.com` or `accounts.google.com`, an audience among the configured client IDs, a subject, and an unexpired `exp` (one minute of clock skew).

## Accounts and linked identities

A linked identity is a provider (`GOOGLE`, later `APPLE`) and the provider's subject ID, stored in `linked_identities` and unique per provider. Sign-in resolves in this order:

1. An identity already linked signs into its account, even if the Google email has changed since.
2. Otherwise a verified Google email that matches an account links to it. If that account's own email was never verified, whoever registered it could not prove they own the address, so Dogear marks the email verified, removes the password and ends all its sessions.
3. Otherwise a new account is created with the verified email, no password, and the Google name (or the email's local part) as display name.

## Configuration

| Property | Default | Meaning |
|---|---|---|
| `dogear.google.client-ids` | empty | OAuth client IDs of the Android and iOS apps; tokens for any other audience are rejected, so an empty list rejects every token |
| `dogear.google.jwk-set-uri` | `https://www.googleapis.com/oauth2/v3/certs` | Where Google publishes its signing keys |

Client IDs are not secret, so they come from environment variables (`DOGEAR_GOOGLE_CLIENT_IDS`, comma-separated), not Vault.

## Tests

`GoogleIdentityProvider` starts WireMock serving a JWKS made from a key the tests generate, so tests sign their own ID tokens, including ones with the wrong key, audience, issuer or expiry.
