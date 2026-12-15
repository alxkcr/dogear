import Constants from "expo-constants";
import { Platform } from "react-native";

const LOCAL_API_URL = "http://localhost:8080";
const PRODUCTION_API_URL = "https://api.usedogear.com";
const ANDROID_EMULATOR_HOST = "10.0.2.2";

export function resolveApiUrl(configured: string | undefined, isDevelopment: boolean, os: string): string {
  const url = configured || (isDevelopment ? LOCAL_API_URL : PRODUCTION_API_URL);
  if (os !== "android") {
    return url;
  }
  return url.replace(/^(https?:\/\/)(localhost|127\.0\.0\.1)(?=[:/]|$)/, `$1${ANDROID_EMULATOR_HOST}`);
}

export const apiUrl = resolveApiUrl(process.env.EXPO_PUBLIC_API_URL, __DEV__, Platform.OS);

export const websiteUrl = "https://usedogear.com";

export function legalUrl(page: "impressum" | "privacy", language: string): string {
  return `${websiteUrl}${language === "de" ? "/de" : ""}/${page}`;
}

export const sentryDsn = process.env.EXPO_PUBLIC_SENTRY_DSN;

export const isProductionBuild = !__DEV__ && Constants.expoConfig?.extra?.variant === "production";

export const googleClientIds = {
  web: process.env.EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID || undefined,
  ios: process.env.EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID || undefined,
};
