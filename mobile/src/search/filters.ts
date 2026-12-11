import type { Genre } from "./useBookSearch";

export const GENRES = [
  "FANTASY",
  "SCIENCE_FICTION",
  "MYSTERY",
  "THRILLER",
  "HORROR",
  "ROMANCE",
  "HISTORICAL_FICTION",
  "ADVENTURE",
  "HUMOR",
  "CLASSICS",
  "POETRY",
  "DRAMA",
  "COMICS",
  "YOUNG_ADULT",
  "CHILDREN",
  "BIOGRAPHY",
  "HISTORY",
  "SCIENCE",
  "PSYCHOLOGY",
  "PHILOSOPHY",
  "RELIGION",
  "SELF_HELP",
  "BUSINESS",
  "POLITICS",
  "TRAVEL",
  "COOKING",
] as const satisfies readonly Genre[];

export const LANGUAGES = ["eng", "ger", "fre", "spa", "ita", "por", "dut", "rus"] as const;

export type BookLanguage = (typeof LANGUAGES)[number];
