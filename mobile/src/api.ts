import { createDogearClient } from "@dogear/api-client";
import { apiUrl } from "./config";

export const api = createDogearClient({
  baseUrl: apiUrl,
  fetch: (input, init) => globalThis.fetch(input, init),
});
