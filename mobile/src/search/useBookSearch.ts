import type { components } from "@dogear/api-client";
import { keepPreviousData, useInfiniteQuery } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { api } from "../api";
import type { BookLanguage } from "./filters";

export type SearchResult = components["schemas"]["SearchResult"];
export type Genre = NonNullable<SearchResult["genres"]>[number];

export type SearchCriteria = {
  query: string;
  genre?: Genre;
  language?: BookLanguage;
};

const PAGE_SIZE = 20;
export const TYPING_PAUSE_MS = 200;

export function useBookSearch(criteria: SearchCriteria) {
  const { genre, language } = criteria;
  const typed = criteria.query.trim();
  const debounced = useDebounced(typed, TYPING_PAUSE_MS);
  const q = typed === "" ? "" : debounced;
  const enabled = q.length > 0 || genre !== undefined || language !== undefined;

  const search = useInfiniteQuery({
    queryKey: ["books", "search", { q, genre, language }],
    enabled,
    initialPageParam: 0,
    placeholderData: keepPreviousData,
    queryFn: async ({ pageParam, signal }) => {
      const { data, error } = await api.GET("/api/v1/books/search", {
        params: {
          query: {
            q: q || undefined,
            genre,
            language,
            page: pageParam,
            size: PAGE_SIZE,
          },
        },
        signal,
      });
      if (error || !data) {
        throw new Error("Search failed");
      }
      return data;
    },
    getNextPageParam: (last) => (last.page.number + 1 < last.page.totalPages ? last.page.number + 1 : undefined),
  });

  const results = search.data?.pages.flatMap((page) => page.content ?? []) ?? [];
  const total = search.data?.pages[0]?.page.totalElements ?? 0;

  return { ...search, enabled, query: q, results, total };
}

function useDebounced<T>(value: T, delayMs: number): T {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const timer = setTimeout(() => setDebounced(value), delayMs);
    return () => clearTimeout(timer);
  }, [value, delayMs]);
  return debounced;
}
