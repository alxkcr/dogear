import type { TFunction } from "i18next";
import type { Reading } from "./queries";

const MINUTE = 60 * 1000;
const HOUR = 60 * MINUTE;
const DAY = 24 * HOUR;

function startOfDay(date: Date) {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate()).getTime();
}

export function formatLastRead(lastReadAt: string | undefined, t: TFunction, language: string, now = new Date()) {
  if (!lastReadAt) {
    return undefined;
  }
  const date = new Date(lastReadAt);
  const elapsed = now.getTime() - date.getTime();
  if (elapsed < MINUTE) {
    return t("reading.lastRead.justNow");
  }
  if (elapsed < HOUR) {
    return t("reading.lastRead.minutes", { count: Math.floor(elapsed / MINUTE) });
  }
  if (elapsed < DAY) {
    return t("reading.lastRead.hours", { count: Math.floor(elapsed / HOUR) });
  }
  const days = Math.round((startOfDay(now) - startOfDay(date)) / DAY);
  if (days <= 1) {
    return t("reading.lastRead.yesterday");
  }
  if (days < 7) {
    return t("reading.lastRead.days", { count: days });
  }
  return t("reading.lastRead.date", { date: new Intl.DateTimeFormat(language, { dateStyle: "medium" }).format(date) });
}

export function formatPercent(percentage: number | undefined, language: string) {
  return new Intl.NumberFormat(language, { style: "percent" }).format((percentage ?? 0) / 100);
}

export function progressParams(reading: Pick<Reading, "currentPage" | "totalPages" | "percentage">, language: string) {
  return {
    page: reading.currentPage ?? 0,
    total: reading.totalPages ?? 0,
    percent: formatPercent(reading.percentage, language),
  };
}
