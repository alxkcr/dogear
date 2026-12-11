import { createDogearClient } from "@dogear/api-client";
import { session } from "./auth/session";
import { apiUrl } from "./config";

const BEARER = /^Bearer (.+)$/;

async function fetchRenewingAccess(input: RequestInfo | URL, init?: RequestInit) {
  const request = new Request(input, init);
  const retry = request.clone();
  const response = await globalThis.fetch(request);
  const sent = BEARER.exec(request.headers.get("Authorization") ?? "")?.[1];
  if (response.status !== 401 || !sent) {
    return response;
  }
  const renewed = await session.renewAccessToken(sent);
  if (!renewed) {
    return response;
  }
  retry.headers.set("Authorization", `Bearer ${renewed}`);
  return globalThis.fetch(retry);
}

export const api = createDogearClient({
  baseUrl: apiUrl,
  accessToken: session.accessToken,
  fetch: fetchRenewingAccess,
});
