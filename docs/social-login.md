# Social login

The mobile app signs the user in with Google or Apple natively and posts the provider's ID token to Dogear, which verifies it and answers with its own token pair (ADR 0007). There is no redirect flow.

## Endpoints

Both sign-in endpoints answer like `POST /api/v1/auth/login` on success and share one rate limit.

| Endpoint | Body |
|---|---|
| `POST /api/v1/auth/oauth/google` | `{"idToken": "<Google ID token>"}` |
| `POST /api/v1/auth/oauth/apple` | `{"idToken": "<Apple identity token>", "authorizationCode": "<code>", "nonce": "<raw nonce>", "name": "<full name>"}` |

For Apple, `nonce` is required exactly when the app put one into the request to Apple, and `name` is optional: Apple hands the user's name to the app only on the first sign-in, so the app should pass it then.

| Response | When |
|---|---|
| 200 token pair | The token is valid |
| 401 `invalid-id-token` | Bad signature, wrong issuer or audience, expired, or malformed; a nonce that does not match; also when the provider's signing keys cannot be fetched |
| 401 `invalid-authorization-code` | Apple rejects the authorization code, or issued it for another Apple user |
| 403 `unverified-provider-email` | A new identity whose provider email is missing or not verified |
| 429 `too-many-requests` | More than 50 attempts per client address in 15 minutes |
| 503 `provider-unavailable` | Apple's token endpoint fails or cannot be reached, rejects Dogear's client credentials (`invalid_client`, logged as an error), or the Apple key is not configured |

## Verification

The token must be an RS256 JWT signed by a key from the provider's JWKS, with an unexpired `exp` (one minute of clock skew) and a subject.

| | Google | Apple |
|---|---|---|
| Issuer | `https://accounts.google.com` or `accounts.google.com` | `https://appleid.apple.com` |
| Audience | one of the configured client IDs | the configured client ID, `com.usedogear.app` |
| Nonce | not checked | the token carries one exactly when the request has a `nonce`, and it is the lowercase hex SHA-256 of it |

Apple sends `email_verified` as a boolean or the string `"true"`; both count.

### Apple authorization code

Apple sends the refresh token needed to revoke a user's Apple sign-in later (unlinking, account deletion) only in exchange for the authorization code. Dogear exchanges the code at Apple's token endpoint with a client secret: an ES256 JWT signed with the Sign in with Apple key, with the team ID as issuer, the client ID as subject, `https://appleid.apple.com` as audience and a five-minute lifetime. The ID token in Apple's answer must belong to the same subject. The refresh token is stored on the linked identity and replaced on every sign-in. A refresh token Dogear no longer keeps is revoked: the one a sign-in replaces, the one of an unlinked identity, and a freshly redeemed one when the sign-in or link fails afterwards.

## Accounts and linked identities

A linked identity is a provider (`GOOGLE` or `APPLE`) and the provider's subject ID, stored in `linked_identities` and unique per provider. Sign-in resolves in this order:

1. An identity already linked signs into its account, even if the provider email has changed since.
2. Otherwise a verified provider email that matches an account links to it. If that account's own email was never verified, whoever registered it could not prove they own the address, so Dogear marks the email verified, removes the password and ends all its sessions.
3. Otherwise a new account is created with the verified email, no password, and the provider's name (or the email's local part) as display name.

An Apple "Hide My Email" address (`…@privaterelay.appleid.com`) is unique to the Apple user and Dogear, so no other account has it and the relay email creates a new account. It reaches an existing account only through explicit linking.

### Managing identities

| Endpoint | Does |
|---|---|
| `GET /api/v1/me/identities` | Lists `{id, provider, linkedAt}` for each linked identity |
| `POST /api/v1/me/identities/google` | Links a Google identity; same body as Google sign-in |
| `POST /api/v1/me/identities/apple` | Links an Apple identity; same body as Apple sign-in, and stores the Apple refresh token |
| `DELETE /api/v1/me/identities/{id}` | Unlinks an identity, 204 |

Linking ignores the provider email, so a relay address can join any account. It answers 201 for a new link, 200 if the identity is already linked to this account, and 409 `identity-already-linked` if it belongs to another account. Unlinking answers 404 `identity-not-found` for an identity of another account and 409 `last-login-method` when the account has no password and this is its only identity. Linking an Apple identity checks for that conflict before redeeming the authorization code. Unlinking an Apple identity revokes its refresh token at Apple's revoke endpoint. Revocation of a replaced or unlinked token runs after the commit as an event through the outbox, so it is retried while Apple is unreachable; a 4xx answer from Apple is logged and not retried. Deleting the account revokes the refresh tokens of all its Apple identities the same way ([Account deletion](account-deletion.md)).

## Apple server-to-server notifications

Apple tells Dogear when a user changes how they use Sign in with Apple. It posts `{"payload": "<JWS>"}` to `POST /api/v1/auth/apple/notifications`, which needs no access token.

The payload must be an RS256 JWS signed by a key from Apple's JWKS (`dogear.apple.jwk-set-uri`), with issuer `https://appleid.apple.com` and the client ID as audience. Its `events` claim names the event `type`, the Apple user (`sub`) and, for email events, the relay `email`. Apple's documentation shows `events` as a JSON object while Apple has been observed sending it as a string holding JSON; Dogear accepts both.

| `type` | Dogear |
|---|---|
| `consent-revoked` | The user stopped using Sign in with Apple for Dogear, and Apple invalidated its tokens. Dogear forgets the Apple refresh token and revokes every refresh token of the account, password sessions included; access tokens already issued run out within 15 minutes. The identity stays linked, so signing in with Apple again reaches the same account. |
| `account-delete` (also `account-deleted`) | The Apple account is gone for good. An account that has no password and no other identity is deleted like `DELETE /api/v1/me`; otherwise only the Apple identity is unlinked. Nothing is revoked at Apple, which already invalidated the tokens. |
| `email-disabled` | The user stopped forwarding from the relay address. If it is the account's email, Dogear stops sending mail to it (verification, password reset, password change notices). |
| `email-enabled` | Forwarding is on again; Dogear sends mail to the address again. |
| anything else | Ignored |

| Response | When |
|---|---|
| 200 | The payload is valid, including events for Apple users Dogear does not know and unknown event types |
| 400 `invalid-apple-notification` | Bad signature, wrong issuer or audience, malformed payload or `events`, or Apple's signing keys cannot be fetched |
| 400 | No `payload` |

### Sources and open points

Checked on 2026-12-09 against Apple's [Processing changes for Sign in with Apple accounts](https://developer.apple.com/documentation/signinwithapple/processing-changes-for-sign-in-with-apple-accounts): the event types `email-enabled`, `email-disabled`, `consent-revoked` and `account-deleted`, the claims `iss`, `aud`, `iat`, `jti` and `events`, and the advice to verify the JWS with Apple's public keys. Apple names the deletion event `account-delete` in older material and sample payloads; Dogear handles both spellings. Apple has no "email changed" event: the relay address of a user never changes, and the email events only switch forwarding on and off.

Relied on without confirmation: that Apple expects a 2xx answer and retries otherwise (the page does not say), that notifications carry no `exp` (Dogear checks `exp` and `nbf` only if present), and that `events` may arrive as a string. Replayed notifications are not detected; every event is idempotent except that an old `email-*` event replayed later could flip forwarding back.

## Configuration

| Property | Default | Meaning |
|---|---|---|
| `dogear.google.client-ids` | empty | OAuth client IDs whose tokens are accepted: the web client ID (the audience of tokens the Android app requests) and the iOS client ID; tokens for any other audience are rejected, so an empty list rejects every token |
| `dogear.google.jwk-set-uri` | `https://www.googleapis.com/oauth2/v3/certs` | Where Google publishes its signing keys |
| `dogear.apple.client-id` | `com.usedogear.app` | The iOS app's bundle ID, the audience of its identity tokens |
| `dogear.apple.team-id` | none | Apple Developer team ID |
| `dogear.apple.key-id` | none | ID of the Sign in with Apple key |
| `dogear.apple.private-key` | none | The key's `.p8` file (PKCS#8 PEM, EC P-256); secret, from Vault |
| `dogear.apple.jwk-set-uri` | `https://appleid.apple.com/auth/keys` | Where Apple publishes its signing keys |
| `dogear.apple.token-uri` | `https://appleid.apple.com/auth/token` | Where authorization codes are exchanged |
| `dogear.apple.revoke-uri` | `https://appleid.apple.com/auth/revoke` | Where refresh tokens are revoked |

Client IDs, the team ID and the key ID are not secret, so they come from environment variables (`DOGEAR_GOOGLE_CLIENT_IDS`, comma-separated, `DOGEAR_APPLE_TEAM_ID`, `DOGEAR_APPLE_KEY_ID`). Without the team ID, key ID and private key, Apple sign-in and linking answer 503. The local Vault seed leaves them out, because only a real Apple key works against Apple.

### Setting up Apple

In the [Apple Developer portal](https://developer.apple.com/account/resources):

1. **App ID:** enable the *Sign in with Apple* capability on `com.usedogear.app`. Native iOS tokens carry this bundle ID as audience, so no Services ID is needed; one becomes necessary only for a web or Android flow, whose tokens carry the Services ID instead.
2. **Key:** create a key with *Sign in with Apple* enabled and bound to that App ID. Download the `.p8` file (possible only once) and note the key ID.
3. **Team ID:** shown under *Membership details*.
4. **Server-to-server notifications:** set the endpoint URL `https://api.usedogear.com/api/v1/auth/apple/notifications` on the App ID's Sign in with Apple configuration.

Store the key in Vault and set the other values in the server's environment:

```sh
vault kv patch secret/dogear/app dogear.apple.private-key=@AuthKey_<key-id>.p8
```

```sh
DOGEAR_APPLE_TEAM_ID=<team-id>
DOGEAR_APPLE_KEY_ID=<key-id>
```

Restart the app afterwards; it reads secrets only at startup. To try Apple locally, patch the same key into the local Vault and set both variables for the `app` service.

### Mobile app

The sign-in screen offers *Continue with Apple* on iOS and *Continue with Google* on both platforms, and Profile → Ways to log in links and unlinks them. The app gets an ID token natively and posts it to the API; Apple's authorization code and a nonce go along, so the API can redeem the code and check the token was issued for this request. The Apple button is Apple's own and comes first, as the App Store asks for apps that offer other social logins. Without `EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID` (and on iOS `EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID`) the app offers no Google sign-in.

The iOS client ID also writes the URL scheme Google needs into `Info.plist`, so changing it needs a native rebuild. Native sign-in needs a development build on a real device or simulator; the Jest tests replace both native SDKs with fakes in `mobile/test/`.

### Setting up Google

In the [Google Cloud console](https://console.cloud.google.com/auth/overview), in a project for Dogear:

1. **Branding:** app name *Dogear*, a support email, the authorized domain `usedogear.com`, the privacy policy `https://usedogear.com/privacy` and the home page `https://usedogear.com`. Under *Data access* the scopes `openid`, `email` and `profile` are enough. Publish the app (*Audience* → *Publish app*); in testing mode only listed test users can sign in.
2. **Web client:** create an OAuth client of type *Web application*, with no origins or redirect URIs. Its client ID is the app's `EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID`; the Android app asks Google for ID tokens with this audience.
3. **Android clients:** create one OAuth client of type *Android* per signing certificate, each with package `com.usedogear.app` and the certificate's SHA-1: the Play app signing key (Play Console → *Test and release* → *App integrity*), the EAS upload key (`npx eas-cli credentials --platform android`) for internal builds, and the debug keystore for local development builds (`keytool -list -v -keystore ~/.android/debug.keystore -storepass android`). Google sign-in on Android fails with `DEVELOPER_ERROR` for a certificate it does not know. These client IDs are not used anywhere else.
4. **iOS client:** create an OAuth client of type *iOS* with bundle ID `com.usedogear.app`. Its client ID is the app's `EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID`.

Then set the app's variables per EAS environment ([mobile README](../mobile/README.md#google-and-apple-sign-in)) and the server's `DOGEAR_GOOGLE_CLIENT_IDS=<web-client-id>,<ios-client-id>`.

For Apple, the app's config sets the *Sign in with Apple* entitlement (`ios.usesAppleSignIn`); EAS enables the matching capability on the App ID when it builds with managed credentials. The server side is in [Setting up Apple](#setting-up-apple).

### Checking on real devices

Native sign-in cannot run in Jest, so a pull request that changes it is checked by hand, against the local stack or a staging API with the client IDs set:

- iOS: *Continue with Apple* creates an account on first use (with name and, if chosen, a relay address), signs in to the same account the second time, and the profile then lists Apple under “Ways to log in”. Cancelling the Apple sheet leaves the sign-in screen unchanged.
- iOS and Android: *Continue with Google* shows the account picker every time, signs in, and links to an existing account with the same verified email.
- Ways to log in: link the other provider, unlink it, link it again from the confirmation, and check that unlinking the only way to log in of a password-less account is refused with an explanation.
- Light and dark mode, English and German, and the largest text size on the sign-in screen and Ways to log in.

## Tests

`GoogleJwksServer` and `AppleIdServer` start WireMock servers serving a JWKS made from keys the tests generate, so tests sign their own ID tokens, including ones with the wrong key, audience, issuer, nonce or expiry. `AppleIdServer` also stubs Apple's token endpoint: `grantFor(token)` registers an authorization code that answers with a refresh token and an ID token for that subject, tests check the client secret against the test's EC key, and `revocationRequests()` lists what Dogear revoked. `notification(type, subject)` signs a server-to-server notification with the same key, optionally with a foreign key, another audience or `events` as an object instead of a string.
