import type { components } from "@dogear/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "../api";
import { useSessionStatus } from "../auth/SessionProvider";
import { PAGE_SIZE, unwrap, usePaged } from "../books/queries";

export type ShelfEntry = components["schemas"]["ShelfEntryResponse"];
export type ShelfStatus = NonNullable<ShelfEntry["status"]>;

export type ShelfMove = components["schemas"]["ChangeStatusRequest"];

export const SHELF_STATUSES = ["WANT_TO_READ", "READING", "READ", "DID_NOT_FINISH"] as const satisfies readonly ShelfStatus[];

const shelfKey = ["me", "shelf"] as const;
const entryKey = (bookId: string) => [...shelfKey, "entry", bookId] as const;
const listsKey = [...shelfKey, "list"] as const;
const listKey = (status: ShelfStatus) => [...listsKey, status] as const;
const readingKey = ["me", "reading"] as const;

function useShelfList(status: ShelfStatus) {
  return usePaged(listKey(status), true, async (page, signal) =>
    unwrap(await api.GET("/api/v1/me/shelf", { params: { query: { status, page, size: PAGE_SIZE } }, signal })),
  );
}

export function useShelf() {
  return {
    WANT_TO_READ: useShelfList("WANT_TO_READ"),
    READING: useShelfList("READING"),
    READ: useShelfList("READ"),
    DID_NOT_FINISH: useShelfList("DID_NOT_FINISH"),
  } satisfies Record<ShelfStatus, unknown>;
}

function useShelfChanged() {
  const queryClient = useQueryClient();
  return () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: shelfKey }),
      queryClient.invalidateQueries({ queryKey: readingKey }),
    ]);
}

export function useMoveShelfEntry(bookId: string) {
  const shelfChanged = useShelfChanged();
  return useMutation({
    mutationFn: async (move: ShelfMove) =>
      unwrap(await api.PATCH("/api/v1/me/shelf/{bookId}", { params: { path: { bookId } }, body: move })),
    onSuccess: shelfChanged,
  });
}

export function useRemoveShelfEntry(bookId: string) {
  const shelfChanged = useShelfChanged();
  return useMutation({
    mutationFn: async () => {
      const { response } = await api.DELETE("/api/v1/me/shelf/{bookId}", { params: { path: { bookId } } });
      if (!response.ok && response.status !== 404) {
        throw new Error(`Request failed with ${response.status}`);
      }
    },
    onSuccess: shelfChanged,
  });
}

export function useShelfEntry(bookId: string) {
  const status = useSessionStatus();
  return useQuery({
    queryKey: entryKey(bookId),
    enabled: status === "signedIn",
    queryFn: async ({ signal }): Promise<ShelfEntry | null> => {
      const { data, response } = await api.GET("/api/v1/me/shelf/{bookId}", { params: { path: { bookId } }, signal });
      if (response.status === 404) {
        return null;
      }
      if (!response.ok || !data) {
        throw new Error(`Request failed with ${response.status}`);
      }
      return data;
    },
  });
}

export function useShelve(bookId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (status: ShelfStatus) => {
      const { data, response } = await api.POST("/api/v1/me/shelf", { body: { bookId, status } });
      if (response.status === 409) {
        return null;
      }
      if (!response.ok || !data) {
        throw new Error(`Request failed with ${response.status}`);
      }
      return data;
    },
    onSuccess: async (entry) => {
      await queryClient.cancelQueries({ queryKey: entryKey(bookId) });
      if (entry) {
        queryClient.setQueryData(entryKey(bookId), entry);
      } else {
        queryClient.invalidateQueries({ queryKey: entryKey(bookId) });
      }
      queryClient.invalidateQueries({ queryKey: listsKey });
    },
  });
}
