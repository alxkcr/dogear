import { getLocales } from "expo-localization";
import { createInstance } from "i18next";
import { initReactI18next } from "react-i18next";
import de from "./de.json";
import en from "./en.json";

export const resources = { en: { translation: en }, de: { translation: de } } as const;

export type Language = keyof typeof resources;

declare module "i18next" {
  interface CustomTypeOptions {
    resources: (typeof resources)["en"];
  }
}

function isLanguage(code: string | null): code is Language {
  return code !== null && code in resources;
}

export function deviceLanguage(): Language {
  return getLocales().map((locale) => locale.languageCode).find(isLanguage) ?? "en";
}

const i18n = createInstance();

i18n.use(initReactI18next).init({
  resources,
  lng: deviceLanguage(),
  fallbackLng: "en",
  interpolation: { escapeValue: false },
});

export default i18n;
