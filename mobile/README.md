# Dogear app

The iOS and Android app: Expo, Expo Router, TanStack Query and the typed client from `packages/api-client` (ADR 0016). Everyone lands on Home: signed-in readers see the books they are reading right now above their recommendations, guests see the top-rated books of a genre. Search, book, author and genre pages work without an account.

## Run it

The app uses development builds, not Expo Go. You need Node 26 (`.nvmrc`), and Xcode for iOS or Android Studio with an emulator for Android.

```sh
npm install                      # from the repo root
cd server && docker compose up -d --build --wait && cd ..
mobile/e2e/seed-local-stack.sh   # import the 1,000-book sample catalog, prepare a reader who may review

cd mobile
npm run ios                      # or: npm run android
```

`npm run ios` and `npm run android` build the native app once and start Metro. After that, `npm start` is enough until a native dependency changes.

### Which API it talks to

| Build | API |
|---|---|
| Development | `http://localhost:8080`, the local Compose stack |
| Preview, production | `https://api.usedogear.com` |

Set `EXPO_PUBLIC_API_URL` to point a build somewhere else. On the Android emulator `localhost` and `127.0.0.1` are rewritten to `10.0.2.2`, the emulator's address for your machine. A physical phone needs your machine's LAN address instead, for example `EXPO_PUBLIC_API_URL=http://192.168.1.20:8080 npm start`.

## Check it

```sh
npm run typecheck
npm run lint
npm test          # Jest screen tests; the network is mocked with MSW
npm run doctor    # Expo's dependency and config checks
npm run check:generated   # the open-source license list matches the dependencies; `npm run generate` rewrites it
```

CI runs all five on every pull request that touches the app.

### End to end

The [Maestro](https://maestro.mobile.dev) flows in `e2e/`: `search.yaml` searches, filters by genre and clears the search; `browse.yaml` opens a book from the results and then its author. `sign-up-and-shelve.yaml` creates an account from a book page, skips the favorite genres, shelves the book and logs out again. `start-reading.yaml` shelves a book as a new reader and starts a reading session from the Shelf tab. `update-progress.yaml` continues from there: it reopens the app on Home, saves the page reached and finishes the book from the same sheet. `verify-email.yaml` signs up, reads the verification link from Mailpit, opens it as `https://usedogear.com/verify-email` and checks that the app confirms the email and the profile stops asking. `reset-password.yaml` signs up, logs out, asks for a password reset, opens the reset link from Mailpit as `https://usedogear.com/reset-password`, chooses a new password in the app and checks that it is logged in. The emulator build is not signed with the certificate in `assetlinks.json`, so the workflow approves the domain for the app with `pm set-app-links-user-selection`. `open-book-link.yaml` looks up “Dune” in the API and opens `https://usedogear.com/books/{id}`, which shows the book in the app. `write-review.yaml` logs in as the reader the seed script prepares (confirmed email, “Dune” read) and posts a review. `delete-account.yaml` signs up, deletes the account after confirming and checks that logging in no longer works. `onboarding.yaml` creates an account, picks favorite genres and filters the recommendations on Home by genre. They run on an Android emulator against the local stack on every push to `main` and nightly (`.github/workflows/mobile-e2e.yml`). To run them locally, start the stack, seed it, install a build on a running emulator or simulator and run:

```sh
maestro test e2e
```

## Builds and releases

EAS profiles live in `eas.json`:

| Profile | For | Channel |
|---|---|---|
| `development` | development client, internal distribution | `development` |
| `preview` | internal testers, production API | `preview` |
| `production` | the stores | `production` |

Bundle ID and Android package: `com.usedogear.app`.

A `mobile-v1.2.3` tag builds both platforms with the `production` profile and submits them to TestFlight and the Play internal track; the version and build numbers come from the tag. JavaScript-only fixes ship as over-the-air updates. See [Mobile releases](../docs/mobile-releases.md).

## Crash reports

Production builds send crashes to Sentry in the EU region (`de.sentry.io`): no personal data, no breadcrumbs, no performance tracing, no session replay. Development and preview builds, and any build without `EXPO_PUBLIC_SENTRY_DSN`, send nothing.

## Configuration

| Variable | Where | Purpose |
|---|---|---|
| `EXPO_PUBLIC_API_URL` | build env | API base URL |
| `EXPO_PUBLIC_SENTRY_DSN` | EAS env | Sentry DSN; crash reporting stays off without it |
| `EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID` | EAS env per environment, or `mobile/.env.local` | Google OAuth web client ID; the app asks Google for ID tokens for this client. Without it the app offers no Google sign-in |
| `EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID` | EAS env per environment, or `mobile/.env.local` | Google OAuth iOS client ID; also writes the URL scheme Google needs into the iOS build. iOS offers no Google sign-in without it |
| `EAS_PROJECT_ID` | EAS env, GitHub `mobile-production` variable | EAS project, enables EAS Update |
| `SENTRY_ORG`, `SENTRY_PROJECT`, `SENTRY_AUTH_TOKEN` | EAS env, the token as a secret | source map upload for production builds |

## Google and Apple sign-in

Each EAS build profile reads its own EAS environment (`development`, `preview`, `production` in `eas.json`), so every profile carries its own Google client IDs. They are not secret: add them as plain text, once per environment.

```sh
npx eas-cli env:create --environment production --name EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID --value <web-client-id> --visibility plaintext
npx eas-cli env:create --environment production --name EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID --value <ios-client-id> --visibility plaintext
```

Setup, in short ([details](../docs/social-login.md#setting-up-google)):

1. In the Google Cloud console create a *Web application* client (its ID is `EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID`), an *iOS* client for `com.usedogear.app` (`EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID`) and one *Android* client per signing certificate's SHA-1.
2. Add both IDs to each EAS environment as above, or to `mobile/.env.local` for local builds, and rebuild natively after changing the iOS ID.
3. Set `DOGEAR_GOOGLE_CLIENT_IDS=<web-client-id>,<ios-client-id>` on the API.
4. Apple needs no client ID in the app: EAS enables *Sign in with Apple* on the App ID; the API's Apple keys are in [Setting up Apple](../docs/social-login.md#setting-up-apple).
