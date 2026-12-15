# Dogear website

The companion site at usedogear.com: Astro with server rendering on Node ([ADR 0017](../docs/adr/0017-astro-web-companion.md)). English lives at the root, German under `/de/`. Only the landing page redirects by browser language; a reader's switch is remembered in a cookie. Pages read the API server-side through `@dogear/api-client` and take their styles from `@dogear/design-tokens`.

## Run it

Requires Node 26. Install once from the repository root, then run the commands from this folder.

```sh
npm install                          # in the repository root
npm run dev                          # dev server at http://localhost:4321
npm run build && npm start           # production build, served by Node
```

The site reads the API at `DOGEAR_API_URL`. To use the local stack instead of production:

```sh
DOGEAR_API_URL=http://localhost:8080 npm run dev
```

The operator's details for the Impressum and privacy policy are configuration, never committed. Without them the pages show bracketed placeholders such as `[OPERATOR_NAME]`, so set them before a deployment goes live. The privacy policy's stable URL for store listings is `https://usedogear.com/privacy` (German: `/de/privacy`). The German legal texts are binding; the English pages say so.

The landing page shows covers from the Classics genre. When the API fails, refuses the request or takes longer than two seconds, the page renders without them.

## Configuration

| Variable | Default | What |
|---|---|---|
| `DOGEAR_API_URL` | `https://api.usedogear.com` | API origin, without `/api/v1` |
| `APP_STORE_URL` | App Store search for Dogear | App Store badge link |
| `PLAY_STORE_URL` | Play Store page of `com.usedogear.app` | Google Play badge link |
| `OPERATOR_NAME`, `OPERATOR_STREET`, `OPERATOR_POSTAL_CODE`, `OPERATOR_CITY` | `[OPERATOR_NAME]` and so on | Operator in the Impressum and privacy policy; must be an address where legal documents can be served |
| `OPERATOR_COUNTRY` | `[OPERATOR_COUNTRY]` | Operator's country as an ISO code such as `DE`, shown in the page's language |
| `OPERATOR_PHONE` | none | Optional phone number in the Impressum |
| `APPLE_TEAM_ID` | `[APPLE_TEAM_ID]` | Apple Developer Team ID in `/.well-known/apple-app-site-association`; Universal Links stay off until it is set |
| `ANDROID_SHA256_CERT_FINGERPRINTS` | `[ANDROID_SHA256_CERT_FINGERPRINTS]` | Comma-separated SHA-256 fingerprints of the Android signing certificates in `/.well-known/assetlinks.json`; App Links stay off until they are set |
| `HOST`, `PORT` | `localhost`, `4321` | Address the Node server listens on |

## Email links

Verification emails link to `/verify-email?token=…` and reset emails to `/reset-password?token=…`. With the app installed, both open the app (ADR-0018), which the two association files under `/.well-known/` allow for `com.usedogear.app`. Without it, the verification page asks for one click and only then posts the token to the API, so a mail scanner that follows the link uses nothing up. The reset page never touches the token: it explains how to choose the new password in the app and links to both stores.

The verification form is only accepted from the site's own origin. In production the reverse proxy must pass the `Host` header and `X-Forwarded-Proto: https`, or the site refuses the form with 403.

## Share links

The app shares books as `/books/{id}` and public profiles as `/u/{userId}`. With the app installed, the association files let these links open the app. Without it, the pages show the book (cover, title, authors, rating, description) or the profile (shelves, books read each year) with Open Graph and Twitter card tags, so messengers preview the cover. "Open in Dogear" uses the app's `dogear://` scheme, because a link to the same site does not open the app from the browser; the store links below it cover readers without the app. German readers are redirected to `/de/…`. Found pages are cacheable for five minutes; unknown books and private or unknown profiles return 404.

## Check and test

```sh
npm run typecheck    # astro check
npm run lint         # ESLint
npm test             # builds the site, then requests pages against a fake API
```

The tests start the production server and a fake API on free ports, then assert status, headers, content and Open Graph tags. Set `WEB_TEST_SKIP_BUILD=true` to reuse an existing `dist/`, as CI does.

## Container

Build from the repository root, since the image includes the shared packages:

```sh
docker build --file web/Dockerfile --tag dogear-web .
docker run --rm -p 4321:4321 -e DOGEAR_API_URL=http://host.docker.internal:8080 dogear-web
```

## Layout

| Path | What |
|---|---|
| `src/pages/` | Routes: landing, `impressum`, `privacy`, `verify-email` and the share pages `books/[id]` and `u/[id]` in English, the same under `de/` in German |
| `src/components/`, `src/layouts/` | Landing page, legal pages, verification page, share pages (`share/`), store links, header, footer and the shared page shell |
| `src/i18n/` | English and German copy, language detection |
| `src/lib/` | API reads (landing covers, verification, share pages), app-link association files and environment configuration |
| `src/middleware.ts` | Language redirect and the remembered choice |
| `public/` | Favicon and Open Graph images |
| `test/` | Page tests and the fake API harness |
