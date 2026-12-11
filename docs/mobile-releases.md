# Mobile releases

A `mobile-v*` tag builds the app for iOS and Android on EAS and submits it to TestFlight and the Play internal track. JavaScript-only fixes reach installed apps over the air through EAS Update. Moving a build to the stores' public tracks stays a manual step (ADR 0016).

| Workflow | Starts on | Does |
|---|---|---|
| [`mobile-release.yml`](../.github/workflows/mobile-release.yml) | a pushed `mobile-v*` tag | checks the app, builds both platforms on EAS and submits them |
| [`mobile-update.yml`](../.github/workflows/mobile-update.yml) | a manual run in GitHub Actions | publishes an over-the-air update to the `production` channel |

## Versions and build numbers

The tag is the only place a version is written down. `mobile-v1.2.3` gives:

| | Value | Rule |
|---|---|---|
| App version (`version`, App Store and Play version name) | `1.2.3` | the tag without `mobile-v` |
| Build number (iOS `buildNumber`, Android `versionCode`) | `10203` | major × 10,000 + minor × 100 + patch |
| Runtime version, which over-the-air updates are keyed by | `1.2.3` | the app version (`appVersion` policy) |

Both workflows stamp the version into `mobile/package.json` with [`mobile/release/stamp.ts`](../mobile/release/stamp.ts) before EAS reads the app config; the committed `package.json` keeps `1.0.0` for local builds. EAS reads the numbers from the app config (`"appVersionSource": "local"` in `eas.json`) and does not count them up itself.

What follows from the rule:

- A tag is `mobile-v` and three plain numbers. Pre-release suffixes such as `-rc.1` are rejected, because the App Store only takes numbers.
- Minor and patch go up to 99, so that a newer version always has a higher build number.
- One version is built once. The stores refuse a build number they have seen, so if a build or upload fails after the stores got it, fix the problem and tag the next patch version. Never move or reuse a tag.

## Shipping a release

1. Make sure the commit is green on `main`. Tag versions in order: a store build of an older version, say `1.1.5` after `1.2.0`, has a lower build number, and Play never offers it to devices that have the newer one. Fix older versions over the air instead.
2. Tag and push it:

   ```sh
   git tag mobile-v1.2.0
   git push origin mobile-v1.2.0
   ```

3. Watch **Mobile release** in GitHub Actions. It first runs typecheck, lint, Jest and `expo-doctor`, then one EAS build per platform, each submitting to its store when it finishes. Builds on the EAS free tier can wait in a queue; the job allows four hours. The EAS dashboard shows the build and submission logs.
4. TestFlight's internal testers get the iOS build once Apple has processed it. Play's internal testers get the Android build right after the upload.

A failed job can be rerun from GitHub Actions while the stores have not accepted that build yet. Once one store has it, a rerun fails on the build number: tag the next patch version.

## Promoting a release

Nothing reaches the public tracks without a person.

**iOS (App Store Connect):**

1. Optionally add the build to an external TestFlight group; the first build of a version goes through Beta App Review.
2. Under **Distribution**, create the version (for example `1.2.0`), pick the build, fill in *What's New* in English and German and submit it for review.
3. Release it manually after approval, or choose automatic release when submitting.

**Android (Play Console):**

1. Under **Test and release → Testing → Internal testing**, open the release and choose **Promote release** to **Closed testing**. Google requires a closed test with at least 12 testers for 14 days before a new personal account can publish to production (#92).
2. From closed testing, promote to **Production**, add release notes in English and German, and start with a staged rollout, for example 20 %, before going to 100 %.

## Over-the-air updates

An update replaces the JavaScript and assets of installed apps without a store review. It only reaches apps with the same runtime version, which is the app version, so an update for `1.2.0` never lands on `1.1.0` or `1.3.0`.

Only JavaScript changes may ship this way. A new native module, a changed config plugin or anything else that changes the native build needs a new tag.

1. Put the fix on a branch whose nearest `mobile-v*` tag is the version you want to fix:
   - the latest release, from `main`, if `main` has no native change since that tag;
   - otherwise a branch from the tag: `git switch -c hotfix/mobile-1.2.0 mobile-v1.2.0`, cherry-pick the fix and push the branch.
2. In GitHub Actions, run **Mobile over-the-air update** on that branch and describe the fix in the message.
3. The workflow finds the nearest tag with `git describe`, stamps its version, and compares the native fingerprint (`@expo/fingerprint`) of the branch with the tag's. If they differ it stops and prints the difference; release a new version instead.
4. It publishes to the `production` channel with the production build profile's environment and uploads the source maps to Sentry, so crashes in the update have readable stack traces.

Apps download the update in the background and run it on their next cold start.

**Rolling an update back:** republish the previous update group from the EAS dashboard, or run `eas update:republish --group <previous group ID>` in `mobile/`. If the bad update was the first one for that version, `eas update:rollback` sends the apps back to the code embedded in their build.

## One-time setup

The workflows need the store accounts from #92. Until these are in place a tag fails at the build or submit step.

**Expo and EAS:**

1. Run `npx eas-cli init` in `mobile/` to create the EAS project and note its ID.
2. Create the EAS environment variables for the `production` environment (and `preview` if you use it):

   ```sh
   npx eas-cli env:create --environment production --name EAS_PROJECT_ID --value <project ID> --visibility plaintext
   npx eas-cli env:create --environment production --name EXPO_PUBLIC_SENTRY_DSN --value <DSN> --visibility plaintext
   npx eas-cli env:create --environment production --name SENTRY_ORG --value <org> --visibility plaintext
   npx eas-cli env:create --environment production --name SENTRY_PROJECT --value <project> --visibility plaintext
   npx eas-cli env:create --environment production --name SENTRY_AUTH_TOKEN --value <token> --visibility secret
   ```

3. Create a robot access token in the Expo account settings for GitHub Actions.

**Apple:**

1. Create the app for `com.usedogear.app` in App Store Connect.
2. Create an App Store Connect API key with the *App Manager* role and add it to EAS with `npx eas-cli credentials --platform ios` (*App Store Connect: Manage your API Key*). Let EAS create the distribution certificate and provisioning profile in the same menu.
3. Add the app's Apple ID (the number under *App Information*) to `eas.json` as `submit.production.ios.ascAppId`, so submissions never need to look the app up interactively. The iOS release job stops before building while it is missing.

**Google:**

1. Create the app for `com.usedogear.app` in the Play Console.
2. Upload the first Android App Bundle by hand: the Play API cannot create an app's first release. Build it with `npx eas-cli build --platform android --profile production` and upload it to internal testing in the Play Console.
3. Create a Google Cloud service account with access to the app in the Play Console (*Users and permissions*, release permissions) and add its JSON key to EAS with `npx eas-cli credentials --platform android` (*Google Service Account*).
4. While the app has never been published, Google only accepts releases as drafts. If submissions fail with *Only releases with status draft may be created on draft app*, set `"releaseStatus": "draft"` next to `"track": "internal"` in `eas.json` and roll each release out by hand in the Play Console until the first production release.

**GitHub:** create an environment named `mobile-production` (*Settings → Environments*). Add required reviewers there if a release or update should wait for an approval.

| Name | Kind | Used by | Purpose |
|---|---|---|---|
| `EXPO_TOKEN` | environment secret | both workflows | Expo robot access token |
| `EAS_PROJECT_ID` | environment variable | both workflows | EAS project, read by `app.config.ts` |
| `SENTRY_AUTH_TOKEN` | environment secret | update | source map upload; skipped when missing |
| `SENTRY_ORG`, `SENTRY_PROJECT` | environment variables | update | Sentry project for the source maps |

The store credentials stay in EAS, not in GitHub.
