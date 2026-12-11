import { themes } from "@dogear/design-tokens";
import type { ConfigContext, ExpoConfig } from "expo/config";

const variant = process.env.APP_VARIANT ?? "development";
const isDevelopment = variant === "development";

export default ({ config }: ConfigContext): ExpoConfig => ({
  ...config,
  name: "Dogear",
  slug: "dogear",
  scheme: "dogear",
  version: "1.0.0",
  orientation: "portrait",
  userInterfaceStyle: "automatic",
  runtimeVersion: { policy: "appVersion" },
  ios: {
    bundleIdentifier: "com.usedogear.app",
    supportsTablet: false,
    config: { usesNonExemptEncryption: false },
  },
  android: {
    package: "com.usedogear.app",
  },
  updates: process.env.EAS_PROJECT_ID
    ? { url: `https://u.expo.dev/${process.env.EAS_PROJECT_ID}` }
    : undefined,
  extra: {
    variant,
    eas: process.env.EAS_PROJECT_ID ? { projectId: process.env.EAS_PROJECT_ID } : undefined,
  },
  plugins: [
    "expo-router",
    "expo-localization",
    "expo-font",
    [
      "expo-splash-screen",
      {
        backgroundColor: themes.light.colors.background.canvas,
        dark: { backgroundColor: themes.dark.colors.background.canvas },
      },
    ],
    ["expo-build-properties", { android: { usesCleartextTraffic: isDevelopment } }],
    [
      "@sentry/react-native/expo",
      {
        url: "https://de.sentry.io/",
        organization: process.env.SENTRY_ORG,
        project: process.env.SENTRY_PROJECT,
      },
    ],
  ],
  experiments: { typedRoutes: true },
});
