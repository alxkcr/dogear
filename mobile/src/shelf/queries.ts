import type { components } from "@dogear/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "../api";
import { useSessionStatus } from "../auth/SessionProvider";

export type ShelfEntry = components["schemas"]["ShelfEntryResponse"];
export type ShelfStatus = NonNullable<ShelfEntry["status"]>;

const entryKey = (bookId: string) => ["me", "shelf", bookId] as const;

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
    },
  });
}
