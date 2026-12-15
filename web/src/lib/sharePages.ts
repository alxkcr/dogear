import { createDogearClient, type components } from "@dogear/api-client";
import { apiBaseUrl } from "./config";

export type SharedBook = components["schemas"]["BookDetails"];
export type SharedProfile = components["schemas"]["PublicProfileResponse"];

export type Shared<T> = { state: "found"; value: T } | { state: "notFound" } | { state: "unavailable" };

const API_TIMEOUT_MS = 3_000;
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export const SHELF_ORDER = ["READING", "WANT_TO_READ", "READ", "DID_NOT_FINISH"] as const;

export function sharedBook(id: string | undefined): Promise<Shared<SharedBook>> {
  return read(id, (client, uuid, signal) =>
    client.GET("/api/v1/books/{id}", { params: { path: { id: uuid } }, signal }),
  );
}

export function sharedProfile(id: string | undefined): Promise<Shared<SharedProfile>> {
  return read(id, (client, uuid, signal) =>
    client.GET("/api/v1/profiles/{userId}", { params: { path: { userId: uuid } }, signal }),
  );
}

async function read<T>(
  id: string | undefined,
  get: (
    client: ReturnType<typeof createDogearClient>,
    uuid: string,
    signal: AbortSignal,
  ) => Promise<{ data?: T; response: Response }>,
): Promise<Shared<T>> {
  if (!id || !UUID.test(id)) {
    return { state: "notFound" };
  }
  try {
    const { data, response } = await get(createDogearClient({ baseUrl: apiBaseUrl() }), id, AbortSignal.timeout(API_TIMEOUT_MS));
    if (response.ok && data) {
      return { state: "found", value: data };
    }
    return response.status === 404 ? { state: "notFound" } : { state: "unavailable" };
  } catch {
    return { state: "unavailable" };
  }
}

export function sharePageHeaders(headers: Headers, shared: Shared<unknown>) {
  if (shared.state === "found") {
    headers.set("Cache-Control", "public, max-age=300");
    return;
  }
  headers.set("Cache-Control", shared.state === "notFound" ? "public, max-age=60" : "no-store");
  headers.set("X-Robots-Tag", "noindex");
}

export function shareStatus(shared: Shared<unknown>) {
  return shared.state === "found" ? 200 : shared.state === "notFound" ? 404 : 503;
}

export function authorNames(authors: { name?: string }[] | undefined) {
  return (authors ?? []).flatMap((author) => (author.name ? [author.name] : [])).join(", ");
}
