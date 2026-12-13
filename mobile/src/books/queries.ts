import type { components } from "@dogear/api-client";
import { useInfiniteQuery, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "../api";

export type BookDetails = components["schemas"]["BookDetails"];
export type BookSummary = components["schemas"]["BookSummary"];
export type Edition = components["schemas"]["EditionResponse"];
export type Author = components["schemas"]["AuthorResponse"];
export type Genre = NonNullable<BookDetails["genres"]>[number];

type Page<T> = { content: T[]; page: components["schemas"]["PageMetadata"] };

export const PAGE_SIZE = 20;
const WORK_ID = /^OL\d{1,18}W$/;

export class NotFoundError extends Error {}

export function unwrap<T>(result: { data?: T; error?: unknown; response: Response }): T {
  if (result.response.status === 404) {
    throw new NotFoundError();
  }
  if (result.error !== undefined || result.data === undefined) {
    throw new Error(`Request failed with ${result.response.status}`);
  }
  return result.data;
}

export function isOpenLibraryWork(id: string) {
  return WORK_ID.test(id);
}

export function useBook(id: string) {
  const queryClient = useQueryClient();
  return useQuery({
    queryKey: ["books", id],
    queryFn: async ({ signal }) => {
      if (!isOpenLibraryWork(id)) {
        return unwrap(await api.GET("/api/v1/books/{id}", { params: { path: { id } }, signal }));
      }
      const book = unwrap(
        await api.GET("/api/v1/books/open-library/works/{workId}", { params: { path: { workId: id } }, signal }),
      );
      if (book.id) {
        queryClient.setQueryData(["books", book.id], book);
      }
      return book;
    },
  });
}

export function useAuthor(id: string) {
  return useQuery({
    queryKey: ["authors", id],
    queryFn: async ({ signal }) => unwrap(await api.GET("/api/v1/authors/{id}", { params: { path: { id } }, signal })),
  });
}

export function useIsbnLookup(isbn: string) {
  const queryClient = useQueryClient();
  return useQuery({
    queryKey: ["isbn", isbn],
    queryFn: async ({ signal }) => {
      const result = await api.GET("/api/v1/books/isbn/{isbn}", { params: { path: { isbn } }, signal });
      if (result.response.status === 404) {
        return null;
      }
      const book = unwrap(result).book;
      if (!book?.id) {
        return null;
      }
      queryClient.setQueryData(["books", book.id], book);
      return book.id;
    },
  });
}

export function usePaged<T>(key: readonly unknown[], enabled: boolean, fetchPage: (page: number, signal: AbortSignal) => Promise<Page<T>>) {
  const query = useInfiniteQuery({
    queryKey: key,
    enabled,
    initialPageParam: 0,
    queryFn: ({ pageParam, signal }) => fetchPage(pageParam, signal),
    getNextPageParam: (last) => (last.page.number + 1 < last.page.totalPages ? last.page.number + 1 : undefined),
  });
  const items = query.data?.pages.flatMap((page) => page.content) ?? [];
  const total = query.data?.pages[0]?.page.totalElements ?? 0;
  const loadMore = () => {
    if (query.hasNextPage && !query.isFetchingNextPage && !query.isFetchNextPageError) {
      query.fetchNextPage();
    }
  };
  return { ...query, items, total, loadMore };
}

export type PagedList<T> = ReturnType<typeof usePaged<T>>;

export function useEditions(bookId: string) {
  return usePaged(["books", bookId, "editions"], true, async (page, signal) =>
    unwrap(
      await api.GET("/api/v1/books/{bookId}/editions", {
        params: { path: { bookId }, query: { page, size: PAGE_SIZE } },
        signal,
      }),
    ),
  );
}

export function useAuthorBooks(authorId: string, enabled: boolean) {
  return usePaged(["authors", authorId, "books"], enabled, async (page, signal) =>
    unwrap(
      await api.GET("/api/v1/authors/{id}/books", {
        params: { path: { id: authorId }, query: { page, size: PAGE_SIZE } },
        signal,
      }),
    ),
  );
}

export function useGenreBooks(genre: Genre) {
  return usePaged(["genres", genre, "books"], true, async (page, signal) =>
    unwrap(
      await api.GET("/api/v1/genres/{genre}/books", {
        params: { path: { genre }, query: { page, size: PAGE_SIZE } },
        signal,
      }),
    ),
  );
}
