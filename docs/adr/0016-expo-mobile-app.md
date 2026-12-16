# 0016 – Expo for the mobile app

**Status:** Accepted · 2026-12-09 · Amended 2026-12-11: Library is the Shelf tab, guests land on Search (#76) · Amended 2026-12-16: four tabs, everyone lands on Home

## Decision
- **One codebase for iOS and Android:** Expo (latest stable SDK when the app shell starts, with its default minimum OS versions), TypeScript strict and Expo Router.
- **Development builds, not Expo Go,** because native Google sign-in needs a native module. EAS Build and Submit on the free tier.
- **Data:** TanStack Query for server state; the typed client from `packages/api-client` (ADR-0015).
- **Auth:** tokens in `expo-secure-store`; a 401 triggers a single in-flight refresh that all waiting requests share. Google via `@react-native-google-signin/google-signin`, Apple via `expo-apple-authentication`, both posting the provider ID token to the API (ADR-0007).
- **Guest mode:** search, book, author and genre pages and the ISBN scanner (`expo-camera`) work without an account; shelving, tracking and reviewing ask for login. App Store guideline 5.1.1 rejects forced sign-up for features that don't need an account.
- **Navigation:** four tabs: Home (launch screen for everyone; the books being read from `GET /api/v1/me/reading` as a row of cards, then recommendations, or top-rated books by genre for guests), Search (with scan), Shelf, Profile.
- **Styling:** `react-native-unistyles` 3 with a typed theme built from `packages/design-tokens`. Light and dark follow the system; there is no in-app switch in v1.
- **Languages:** English and German from day one with `expo-localization` and i18next.
- **Crashes:** Sentry in the EU region, crashes only, no personal data, no session replay, no analytics.
- **Tests:** Jest and React Native Testing Library for logic and components; Maestro flows end to end.
- **Releases:** a tag such as `mobile-v1.2.0` builds both platforms on EAS and submits to TestFlight and the Play internal track; promotion is manual. JavaScript-only fixes ship through EAS Update on the `production` channel with the `appVersion` runtime policy.
- **Identity:** bundle ID and Android package `com.usedogear.app`.

## Alternatives
- **Kotlin or Compose Multiplatform:** closer to the Java backend, but a smaller ecosystem for native sign-in and OTA updates. Rejected.
- **Native Swift and Kotlin:** two apps to build and keep in sync. Rejected.
- **NativeWind:** Tailwind classes need their own toolchain and don't map one-to-one to the design tokens. Rejected.

## Out of scope for v1
Offline mode, push notifications, admin and moderation screens, tablet layouts, an in-app theme switch.
