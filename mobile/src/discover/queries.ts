import { api } from "../api";
import { unwrap, usePaged, type Genre } from "../books/queries";

const PAGE_SIZE = 20;

export function useRecommendations(genre: Genre | undefined, enabled: boolean) {
  return usePaged(["me", "recommendations", genre ?? "all"], enabled, async (page, signal) =>
    unwrap(
      await api.GET("/api/v1/me/recommendations", {
        params: { query: { genre, page, size: PAGE_SIZE } },
        signal,
      }),
    ),
  );
}

export async function saveFavoriteGenres(favoriteGenres: Genre[]) {
  return unwrap(await api.PATCH("/api/v1/me", { body: { favoriteGenres } }));
}
