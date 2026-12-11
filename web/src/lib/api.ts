import { createDogearClient, type components } from "@dogear/api-client";
import { apiBaseUrl } from "./config";

type BookSummary = components["schemas"]["BookSummary"];

export interface CoverBook {
  title: string;
  authors: string;
  cover: string;
}

const API_TIMEOUT_MS = 2_000;
const LANDING_COVERS = 6;

export async function landingCovers(): Promise<CoverBook[]> {
  const client = createDogearClient({ baseUrl: apiBaseUrl() });
  try {
    const { data } = await client.GET("/api/v1/genres/{genre}/books", {
      params: { path: { genre: "CLASSICS" }, query: { size: 24 } },
      signal: AbortSignal.timeout(API_TIMEOUT_MS),
    });
    return (data?.content ?? []).flatMap(toCoverBook).slice(0, LANDING_COVERS);
  } catch {
    return [];
  }
}

function toCoverBook(book: BookSummary): CoverBook[] {
  if (!book.title || !book.cover?.medium) {
    return [];
  }
  const authors = (book.authors ?? []).flatMap((author) => (author.name ? [author.name] : []));
  return [{ title: book.title, authors: authors.join(", "), cover: book.cover.medium }];
}
