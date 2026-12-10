import createClient, { type Client, type Middleware } from "openapi-fetch";
import type { paths } from "./schema";

export type { components, operations, paths } from "./schema";

export type DogearClient = Client<paths>;

export type AccessTokenHook = () => string | null | undefined | Promise<string | null | undefined>;

export interface DogearClientOptions {
  baseUrl: string;
  accessToken?: AccessTokenHook;
  fetch?: typeof globalThis.fetch;
}

const TOKENLESS_PATH_PREFIX = "/api/v1/auth/";

export function createDogearClient({ baseUrl, accessToken, fetch }: DogearClientOptions): DogearClient {
  const client = createClient<paths>({ baseUrl, fetch });
  if (accessToken) {
    client.use(bearerToken(accessToken));
  }
  return client;
}

function bearerToken(accessToken: AccessTokenHook): Middleware {
  return {
    async onRequest({ request, schemaPath }) {
      if (schemaPath.startsWith(TOKENLESS_PATH_PREFIX)) {
        return request;
      }
      const token = await accessToken();
      if (token) {
        request.headers.set("Authorization", `Bearer ${token}`);
      }
      return request;
    },
  };
}
