import type { Language } from "../i18n/language";

export const repositoryUrl = "https://github.com/alxkcr/dogear";

export const openLibraryUrl = "https://openlibrary.org";

export const contactEmail = "dogear@usedogear.com";

export function apiBaseUrl() {
  return process.env.DOGEAR_API_URL ?? "https://api.usedogear.com";
}

export function storeUrls() {
  return {
    appStore: process.env.APP_STORE_URL ?? "https://apps.apple.com/search?term=Dogear",
    playStore: process.env.PLAY_STORE_URL ?? "https://play.google.com/store/apps/details?id=com.usedogear.app",
  };
}

export const appId = "com.usedogear.app";

export function appLinkIdentity() {
  const fingerprints = (process.env.ANDROID_SHA256_CERT_FINGERPRINTS ?? "")
    .split(",")
    .map((fingerprint) => fingerprint.trim())
    .filter(Boolean);
  return {
    appleTeamId: process.env.APPLE_TEAM_ID?.trim() || "[APPLE_TEAM_ID]",
    androidCertificateFingerprints: fingerprints.length > 0 ? fingerprints : ["[ANDROID_SHA256_CERT_FINGERPRINTS]"],
  };
}

export interface Operator {
  name: string;
  street: string;
  postalCode: string;
  city: string;
  country: string;
  phone: string | null;
}

export function operator(language: Language): Operator {
  const required = (variable: string) => process.env[variable]?.trim() || `[${variable}]`;
  const country = process.env.OPERATOR_COUNTRY?.trim();
  return {
    name: required("OPERATOR_NAME"),
    street: required("OPERATOR_STREET"),
    postalCode: required("OPERATOR_POSTAL_CODE"),
    city: required("OPERATOR_CITY"),
    country: country ? (new Intl.DisplayNames([language], { type: "region" }).of(country) ?? country) : "[OPERATOR_COUNTRY]",
    phone: process.env.OPERATOR_PHONE?.trim() || null,
  };
}
