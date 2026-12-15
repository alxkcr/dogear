import type { components } from "@dogear/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "../api";
import { unwrap } from "../books/queries";

export type Reading = components["schemas"]["ReadingResponse"];

const readingKey = ["me", "reading"] as const;

export function useCurrentlyReading() {
  return useQuery({
    queryKey: readingKey,
    queryFn: async ({ signal }) => unwrap(await api.GET("/api/v1/me/reading", { signal })),
  });
}

export function useRecordProgress(bookId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (currentPage: number) =>
      unwrap(await api.POST("/api/v1/me/shelf/{bookId}/progress", { params: { path: { bookId } }, body: { currentPage } })),
    onSuccess: (session) => {
      queryClient.setQueryData<Reading[]>(readingKey, (reading) =>
        reading?.map((each) =>
          each.bookId === bookId
            ? { ...each, currentPage: session.currentPage, percentage: session.percentage, lastReadAt: session.lastReadAt }
            : each,
        ),
      );
      return queryClient.invalidateQueries({ queryKey: readingKey });
    },
  });
}
