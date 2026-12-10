import type { components } from "@dogear/api-client";
import { keepPreviousData, useInfiniteQuery } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { api } from "../api";

export type SearchResult = components["schemas"]["SearchResult"];
export type Genre = NonNullable<SearchResult["genres"]>[number];

export type SearchCriteria = {
  query: string;
  genre?: Genre;
  language?: string;
};

const PAGE_SIZE = 20;
const TYPING_PAUSE_MS = 300;

export function useBookSearch(criteria: SearchCriteria) {
  const settled = useSettled(criteria);
  const q = settled.query.trim();
  const enabled = q.length > 0 || settled.genre !== undefined || settled.language !== undefined;

  const search = useInfiniteQuery({
    queryKey: ["books", "search", { q, genre: settled.genre, language: settled.language }],
    enabled,
    initialPageParam: 0,
    placeholderData: keepPreviousData,
    queryFn: async ({ pageParam, signal }) => {
      const { data, error } = await api.GET("/api/v1/books/search", {
        params: {
          query: {
            q: q || undefined,
            genre: settled.genre,
            language: settled.language,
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

function useSettled(criteria: SearchCriteria): SearchCriteria {
  const [settled, setSettled] = useState(criteria);
  const { query, genre, language } = criteria;
  useEffect(() => {
    const timer = setTimeout(() => setSettled({ query, genre, language }), TYPING_PAUSE_MS);
    return () => clearTimeout(timer);
  }, [query, genre, language]);
  return settled;
}
