import { describe, expect, it } from "vitest";
import { createDogearClient } from "./index";

function fakeApi(body: unknown = {}, status = 200) {
  const requests: Request[] = [];
  const fetch = async (input: RequestInfo | URL, init?: RequestInit) => {
    requests.push(new Request(input, init));
    return new Response(JSON.stringify(body), {
      status,
      headers: { "Content-Type": "application/json" },
    });
  };
  return { fetch, requests };
}

describe("createDogearClient", () => {
  it("sends requests to the configured base URL and returns the parsed body", async () => {
    const api = fakeApi([{ genre: "FANTASY", name: "Fantasy" }]);
    const client = createDogearClient({ baseUrl: "https://api.usedogear.com/", fetch: api.fetch });

    const { data } = await client.GET("/api/v1/genres");

    expect(api.requests[0]?.url).toBe("https://api.usedogear.com/api/v1/genres");
    expect(data).toEqual([{ genre: "FANTASY", name: "Fantasy" }]);
  });

  it("sends the access token from the auth hook as a bearer token", async () => {
    const api = fakeApi();
    const client = createDogearClient({
      baseUrl: "https://api.usedogear.com",
      fetch: api.fetch,
      accessToken: async () => "token-123",
    });

    await client.GET("/api/v1/me");

    expect(api.requests[0]?.headers.get("Authorization")).toBe("Bearer token-123");
  });

  it("sends no Authorization header when the auth hook has no token", async () => {
    const api = fakeApi();
    const client = createDogearClient({
      baseUrl: "https://api.usedogear.com",
      fetch: api.fetch,
      accessToken: () => undefined,
    });

    await client.GET("/api/v1/genres");

    expect(api.requests[0]?.headers.has("Authorization")).toBe(false);
  });

  it("never sends the access token to the token-less auth endpoints", async () => {
    const api = fakeApi();
    const client = createDogearClient({
      baseUrl: "https://api.usedogear.com",
      fetch: api.fetch,
      accessToken: () => "expired-token",
    });

    await client.POST("/api/v1/auth/refresh", { body: { refreshToken: "refresh-123" } });

    expect(api.requests[0]?.headers.has("Authorization")).toBe(false);
  });
});
