import { themes } from "@dogear/design-tokens";
import type { ConfigContext, ExpoConfig } from "expo/config";
import { version } from "./package.json";
import { releaseOf } from "./release/version.ts";

const variant = process.env.APP_VARIANT ?? "development";
const isDevelopment = variant === "development";
const release = releaseOf(version);

const GOOGLE_CLIENT_SUFFIX = ".apps.googleusercontent.com";
const googleIosClientId = process.env.EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID;
const googleSignIn: [string, { iosUrlScheme: string }][] = googleIosClientId?.endsWith(GOOGLE_CLIENT_SUFFIX)
  ? [
      [
        "@react-native-google-signin/google-signin",
        { iosUrlScheme: `com.googleusercontent.apps.${googleIosClientId.slice(0, -GOOGLE_CLIENT_SUFFIX.length)}` },
      ],
    ]
  : [];

const LINK_HOST = "usedogear.com";
const APP_LINK_PATHS = [
  { path: "/verify-email" },
  { path: "/reset-password" },
  { pathPrefix: "/books/" },
  { pathPrefix: "/u/" },
];

export default ({ config }: ConfigContext): ExpoConfig => ({
  ...config,
  name: "Dogear",
  slug: "dogear",
  scheme: "dogear",
  version: release.version,
  orientation: "portrait",
  userInterfaceStyle: "automatic",
  runtimeVersion: { policy: "appVersion" },
  ios: {
    bundleIdentifier: "com.usedogear.app",
    buildNumber: String(release.buildNumber),
    supportsTablet: false,
    usesAppleSignIn: true,
    config: { usesNonExemptEncryption: false },
    infoPlist: { CFBundleAllowMixedLocalizations: true },
    associatedDomains: [`applinks:${LINK_HOST}`],
  },
  android: {
    package: "com.usedogear.app",
    versionCode: release.buildNumber,
    intentFilters: [
      {
        action: "VIEW",
        autoVerify: true,
        data: APP_LINK_PATHS.map((path) => ({ scheme: "https", host: LINK_HOST, ...path })),
        category: ["BROWSABLE", "DEFAULT"],
      },
    ],
  },
  updates: process.env.EAS_PROJECT_ID
    ? { url: `https://u.expo.dev/${process.env.EAS_PROJECT_ID}` }
    : undefined,
  extra: {
    variant,
    eas: process.env.EAS_PROJECT_ID ? { projectId: process.env.EAS_PROJECT_ID } : undefined,
  },
  locales: {
    de: {
      ios: {
        NSCameraUsageDescription:
          "Dogear nutzt die Kamera, um den Barcode eines Buchs zu scannen und genau diese Ausgabe zu finden.",
      },
    },
  },
  plugins: [
    "expo-router",
    [
      "expo-camera",
      {
        cameraPermission: "Dogear uses the camera to scan a book’s barcode and find that edition.",
        microphonePermission: false,
        recordAudioAndroid: false,
      },
    ],
    "expo-localization",
    "expo-font",
    ["expo-secure-store", { faceIDPermission: false }],
    "expo-apple-authentication",
    ...googleSignIn,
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
