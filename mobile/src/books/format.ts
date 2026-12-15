import type { TFunction } from "i18next";
import en from "../i18n/en.json";

type Named = { name?: string };

export function formatRating(rating: number | undefined, reviewCount: number | undefined, language: string) {
  if (rating === undefined || !reviewCount) {
    return undefined;
  }
  return new Intl.NumberFormat(language, { minimumFractionDigits: 1, maximumFractionDigits: 1 }).format(rating);
}

export function formatByline(authors: Named[] | undefined, year: number | undefined) {
  return [authors?.map((author) => author.name).join(", "), year].filter(Boolean).join(" · ");
}

export function languageName(code: string | undefined, t: TFunction) {
  if (!code) {
    return undefined;
  }
  return code in en.languages ? t(`languages.${code as keyof typeof en.languages}`) : code;
}

export function bookHref(book: { id?: string; openLibraryKey?: string }) {
  if (book.id) {
    return `/books/${book.id}` as const;
  }
  const workId = book.openLibraryKey?.split("/").pop();
  return workId ? (`/books/${workId}` as const) : undefined;
}
