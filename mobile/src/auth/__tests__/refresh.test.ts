import { http, HttpResponse } from "msw";
import { api } from "../../api";
import { peekSecureStore, setItemAsync } from "../../../test/secureStore";
import { server } from "../../../test/server";
import { session } from "../session";

const API = "http://api.test/api/v1";
const profile = { displayName: "Ada", email: "ada@example.com", emailVerified: true, favoriteGenres: [] };

async function signedInWith(accessToken: string, refreshToken: string) {
  await setItemAsync("dogear.session", JSON.stringify({ accessToken, refreshToken }));
  await session.restore();
}

function serveProtected() {
  const seen: string[] = [];
  server.use(
    http.get(`${API}/me`, ({ request }) => {
      const authorization = request.headers.get("Authorization") ?? "";
      seen.push(authorization);
      return authorization === "Bearer access-2"
        ? HttpResponse.json(profile)
        : HttpResponse.json({ title: "Unauthorized" }, { status: 401 });
    }),
  );
  return seen;
}

describe("access token refresh", () => {
  it("renews an expired access token once for concurrent requests and retries them", async () => {
    await signedInWith("access-1", "refresh-1");
    serveProtected();
    const refreshes: unknown[] = [];
    server.use(
      http.post(`${API}/auth/refresh`, async ({ request }) => {
        refreshes.push(await request.json());
        return HttpResponse.json({ accessToken: "access-2", refreshToken: "refresh-2", tokenType: "Bearer" });
      }),
    );

    const results = await Promise.all([api.GET("/api/v1/me"), api.GET("/api/v1/me"), api.GET("/api/v1/me")]);

    expect(results.map(({ data }) => data?.displayName)).toEqual(["Ada", "Ada", "Ada"]);
    expect(refreshes).toEqual([{ refreshToken: "refresh-1" }]);
    expect(JSON.parse(peekSecureStore("dogear.session") ?? "{}")).toEqual({
      accessToken: "access-2",
      refreshToken: "refresh-2",
    });
  });

  it("signs the reader out when the refresh token is rejected", async () => {
    await signedInWith("access-1", "refresh-1");
    serveProtected();
    server.use(
      http.post(`${API}/auth/refresh`, () =>
        HttpResponse.json({ type: "https://api.usedogear.com/problems/invalid-token" }, { status: 401 }),
      ),
    );

    const results = await Promise.all([api.GET("/api/v1/me"), api.GET("/api/v1/me")]);

    expect(results.map(({ response }) => response.status)).toEqual([401, 401]);
    expect(session.status()).toBe("signedOut");
    expect(peekSecureStore("dogear.session")).toBeNull();
  });

  it("keeps the reader signed out when they log out while a refresh is under way", async () => {
    await signedInWith("access-1", "refresh-1");
    serveProtected();
    let answerRefresh = () => {};
    const refreshStarted = new Promise<void>((started) => {
      server.use(
        http.post(`${API}/auth/logout`, () => new HttpResponse(null, { status: 204 })),
        http.post(`${API}/auth/refresh`, async () => {
          await new Promise<void>((resolve) => {
            answerRefresh = resolve;
            started();
          });
          return HttpResponse.json({ accessToken: "access-2", refreshToken: "refresh-2", tokenType: "Bearer" });
        }),
      );
    });

    const request = api.GET("/api/v1/me");
    await refreshStarted;
    await session.signOut();
    answerRefresh();
    const { response } = await request;

    expect(response.status).toBe(401);
    expect(session.status()).toBe("signedOut");
    expect(peekSecureStore("dogear.session")).toBeNull();
  });
});
