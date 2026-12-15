export const languages = ["en", "de"] as const;

export type Language = (typeof languages)[number];

export const LANGUAGE_COOKIE = "lang";

export function isLanguage(value: string | null | undefined): value is Language {
  return languages.some((language) => language === value);
}

export function homePath(language: Language) {
  return language === "en" ? "/" : `/${language}/`;
}

export function homePaths(): Record<Language, string> {
  return { en: homePath("en"), de: homePath("de") };
}

export type LegalPage = "impressum" | "privacy";

export function legalPath(language: Language, page: LegalPage) {
  return language === "en" ? `/${page}` : `/${language}/${page}`;
}

export function legalPaths(page: LegalPage): Record<Language, string> {
  return { en: legalPath("en", page), de: legalPath("de", page) };
}

export function verifyEmailPath(language: Language) {
  return language === "en" ? "/verify-email" : `/${language}/verify-email`;
}

export function verifyEmailPaths(): Record<Language, string> {
  return { en: verifyEmailPath("en"), de: verifyEmailPath("de") };
}

export function resetPasswordPath(language: Language) {
  return language === "en" ? "/reset-password" : `/${language}/reset-password`;
}

export function resetPasswordPaths(): Record<Language, string> {
  return { en: resetPasswordPath("en"), de: resetPasswordPath("de") };
}

export function preferredLanguage(acceptLanguage: string | null): Language {
  const ranked = (acceptLanguage ?? "")
    .split(",")
    .map((entry, index) => {
      const [range = "", ...parameters] = entry.trim().split(";");
      const quality = parameters.map((parameter) => parameter.trim()).find((parameter) => parameter.startsWith("q="));
      return { language: range.split("-")[0]?.toLowerCase(), quality: quality ? Number(quality.slice(2)) : 1, index };
    })
    .filter((entry) => entry.quality > 0 && isLanguage(entry.language))
    .sort((a, b) => b.quality - a.quality || a.index - b.index);
  const first = ranked[0]?.language;
  return isLanguage(first) ? first : "en";
}

export function bookPath(language: Language, id: string) {
  return language === "en" ? `/books/${id}` : `/${language}/books/${id}`;
}

export function bookPaths(id: string): Record<Language, string> {
  return { en: bookPath("en", id), de: bookPath("de", id) };
}

export function profilePath(language: Language, id: string) {
  return language === "en" ? `/u/${id}` : `/${language}/u/${id}`;
}

export function profilePaths(id: string): Record<Language, string> {
  return { en: profilePath("en", id), de: profilePath("de", id) };
}
