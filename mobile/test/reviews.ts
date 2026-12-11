import { http, HttpResponse } from "msw";
import { session } from "../src/auth/session";
import { server } from "./server";

export const API = "http://api.test/api/v1";
export const DUNE_ID = "6f1c2a4e-0000-4000-8000-000000000001";

export const dune = { id: DUNE_ID, title: "Dune", authors: [{ name: "Frank Herbert" }], genres: [], subjects: [] };
export const emptyPage = { content: [], page: { size: 20, number: 0, totalElements: 0, totalPages: 0 } };
export const reader = { displayName: "Ada", email: "ada@example.com", emailVerified: true, favoriteGenres: [] };

export const bensReview = {
  id: "r-ben",
  bookId: DUNE_ID,
  reviewer: { displayName: "Ben" },
  rating: 4,
  text: "The desert does the talking.",
  spoiler: false,
  createdAt: "2026-11-03T12:00:00Z",
  updatedAt: "2026-11-03T12:00:00Z",
};

export const cleosSpoiler = {
  id: "r-cleo",
  bookId: DUNE_ID,
  reviewer: { displayName: "Cleo" },
  rating: 2,
  text: "Paul drinks the Water of Life.",
  spoiler: true,
  createdAt: "2026-10-20T12:00:00Z",
  updatedAt: "2026-10-20T12:00:00Z",
};

export const adasReview = {
  id: "r-ada",
  bookId: DUNE_ID,
  reviewer: { displayName: "Ada" },
  rating: 5,
  text: "Read it twice.",
  spoiler: false,
  createdAt: "2026-12-01T12:00:00Z",
  updatedAt: "2026-12-01T12:00:00Z",
};

export function page(content: unknown[]) {
  return { content, page: { size: 20, number: 0, totalElements: content.length, totalPages: 1 } };
}

export function problem(type: string, status: number) {
  return HttpResponse.json({ type: `https://api.usedogear.com/problems/${type}`, status }, { status });
}

export function serveDune(reviews: unknown[] = []) {
  server.use(
    http.get(`${API}/books/${DUNE_ID}`, () => HttpResponse.json(dune)),
    http.get(`${API}/books/${DUNE_ID}/editions`, () => HttpResponse.json(emptyPage)),
    http.get(`${API}/books/${DUNE_ID}/reviews`, ({ request }) =>
      request.headers.has("Authorization") ? HttpResponse.json(page(reviews)) : problem("unauthorized", 401),
    ),
  );
}

type Reader = { profile?: object; shelfStatus?: string | null; review?: object };

export async function signInAs({ profile = reader, shelfStatus = "READ", review }: Reader = {}) {
  server.use(
    http.get(`${API}/me`, () => HttpResponse.json(profile)),
    http.get(`${API}/me/shelf/${DUNE_ID}`, () =>
      shelfStatus ? HttpResponse.json({ status: shelfStatus, book: dune }) : problem("shelf-entry-not-found", 404),
    ),
    http.get(`${API}/me/reviews/${DUNE_ID}`, () => (review ? HttpResponse.json(review) : problem("review-not-found", 404))),
  );
  await session.signIn({ accessToken: "access-1", refreshToken: "refresh-1", tokenType: "Bearer", expiresIn: 900 });
}
