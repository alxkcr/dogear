import type { components } from "@dogear/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "../api";
import { useSessionStatus } from "../auth/SessionProvider";
import { unwrap, usePaged } from "../books/queries";

export type Review = components["schemas"]["ReviewResponse"];
export type ReviewDraft = components["schemas"]["ReviewRequest"];

export type ReviewProblem =
  | "emailNotVerified"
  | "bookNotStarted"
  | "alreadyReviewed"
  | "alreadyReported"
  | "gone"
  | "offline"
  | "unexpected";

const PAGE_SIZE = 20;

const PROBLEM_TYPES: Record<string, ReviewProblem> = {
  "email-not-verified": "emailNotVerified",
  "book-not-started": "bookNotStarted",
  "review-already-exists": "alreadyReviewed",
  "review-already-reported": "alreadyReported",
  "review-not-found": "gone",
};

export class ReviewError extends Error {
  constructor(readonly problem: ReviewProblem) {
    super(`The review request was rejected: ${problem}`);
  }
}

export function reviewProblem(error: unknown): ReviewProblem {
  if (error instanceof ReviewError) {
    return error.problem;
  }
  return (error as Error | undefined)?.name === "TypeError" ? "offline" : "unexpected";
}

function accepted<T>({ data, error, response }: { data?: T; error?: unknown; response: Response }): T {
  if (!response.ok) {
    const type = (error as { type?: string } | undefined)?.type ?? "";
    throw new ReviewError(PROBLEM_TYPES[type.slice(type.lastIndexOf("/") + 1)] ?? "unexpected");
  }
  return data as T;
}

const ownKey = (bookId: string) => ["me", "reviews", bookId] as const;
const listKey = (bookId: string) => ["books", bookId, "reviews"] as const;

export function useBookReviews(bookId: string) {
  const status = useSessionStatus();
  return usePaged(listKey(bookId), status === "signedIn", async (page, signal) =>
    unwrap(
      await api.GET("/api/v1/books/{bookId}/reviews", {
        params: { path: { bookId }, query: { page, size: PAGE_SIZE } },
        signal,
      }),
    ),
  );
}

export function useOwnReview(bookId: string) {
  const status = useSessionStatus();
  return useQuery({
    queryKey: ownKey(bookId),
    enabled: status === "signedIn",
    queryFn: async ({ signal }): Promise<Review | null> => {
      const result = await api.GET("/api/v1/me/reviews/{bookId}", { params: { path: { bookId } }, signal });
      return result.response.status === 404 ? null : accepted(result);
    },
  });
}

function useReviewChanged(bookId: string) {
  const queryClient = useQueryClient();
  return (review: Review | null) => {
    queryClient.setQueryData(ownKey(bookId), review);
    queryClient.invalidateQueries({ queryKey: listKey(bookId) });
    queryClient.invalidateQueries({
      predicate: ({ queryKey, state }) =>
        queryKey.length === 2 && queryKey[0] === "books" && (state.data as { id?: string } | undefined)?.id === bookId,
    });
  };
}

function useRecheckOnRejection(bookId?: string) {
  const queryClient = useQueryClient();
  return (error: unknown) => {
    const problem = reviewProblem(error);
    if (problem === "emailNotVerified") {
      queryClient.invalidateQueries({ queryKey: ["me", "profile"] });
    }
    if (bookId && (problem === "alreadyReviewed" || problem === "gone")) {
      queryClient.invalidateQueries({ queryKey: ownKey(bookId) });
    }
  };
}

export function useSaveReview(bookId: string, existing: boolean) {
  const changed = useReviewChanged(bookId);
  const recheck = useRecheckOnRejection(bookId);
  return useMutation({
    onError: recheck,
    mutationFn: async (body: ReviewDraft) =>
      accepted(
        existing
          ? await api.PUT("/api/v1/me/reviews/{bookId}", { params: { path: { bookId } }, body })
          : await api.POST("/api/v1/books/{bookId}/reviews", { params: { path: { bookId } }, body }),
      ),
    onSuccess: changed,
  });
}

export function useDeleteReview(bookId: string) {
  const changed = useReviewChanged(bookId);
  const recheck = useRecheckOnRejection(bookId);
  return useMutation({
    onError: recheck,
    mutationFn: async () => accepted(await api.DELETE("/api/v1/me/reviews/{bookId}", { params: { path: { bookId } } })),
    onSuccess: () => changed(null),
  });
}

export function useReportReview(reviewId: string) {
  const recheck = useRecheckOnRejection();
  return useMutation({
    onError: recheck,
    mutationFn: async (reason: string) =>
      accepted(await api.POST("/api/v1/reviews/{reviewId}/reports", { params: { path: { reviewId } }, body: { reason } })),
  });
}
