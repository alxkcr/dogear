import { fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import { appleAccount } from "../../../test/appleAuthentication";
import { googleAccount } from "../../../test/googleSignIn";
import { renderAt } from "../../../test/render";
import { server } from "../../../test/server";
import { session } from "../../auth/session";

const API = "http://api.test/api/v1";
const profile = { displayName: "Ada", email: "ada@example.com", emailVerified: true, favoriteGenres: ["FANTASY"] };
const GOOGLE_ID = "0b6f7c1e-0000-4000-8000-000000000001";
const APPLE_ID = "0b6f7c1e-0000-4000-8000-000000000002";
const google = { id: GOOGLE_ID, provider: "GOOGLE", linkedAt: "2026-12-01T09:30:00Z" };
const apple = { id: APPLE_ID, provider: "APPLE", linkedAt: "2026-12-03T09:30:00Z" };

async function signedIn() {
  await session.signIn({ accessToken: "access-1", refreshToken: "refresh-1" });
}

function serveIdentities(initial: object[]) {
  let identities = [...initial];
  const requests: { method: string; path: string; body?: unknown }[] = [];
  server.use(
    http.get(`${API}/me`, () => HttpResponse.json(profile)),
    http.get(`${API}/me/identities`, () => HttpResponse.json(identities)),
    http.post(`${API}/me/identities/google`, async ({ request }) => {
      requests.push({ method: "POST", path: "google", body: await request.json() });
      identities = [...identities, google];
      return HttpResponse.json(google);
    }),
    http.post(`${API}/me/identities/apple`, async ({ request }) => {
      requests.push({ method: "POST", path: "apple", body: await request.json() });
      identities = [...identities, apple];
      return HttpResponse.json(apple);
    }),
    http.delete(`${API}/me/identities/:id`, ({ params }) => {
      requests.push({ method: "DELETE", path: String(params.id) });
      identities = identities.filter((identity) => (identity as { id: string }).id !== params.id);
      return new HttpResponse(null, { status: 204 });
    }),
  );
  return requests;
}

describe("ways to log in", () => {
  it("opens from the profile and lists linked identities", async () => {
    await signedIn();
    serveIdentities([google]);
    await renderAt("/profile");

    await fireEvent.press(await screen.findByRole("link", { name: "Ways to log in" }));

    expect(await screen.findByText("Linked on Dec 1, 2026")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Unlink Google" })).toBeOnTheScreen();
    expect(screen.getByText("Not linked")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Link Apple" })).toBeOnTheScreen();
  });

  it("links Google with the ID token of the chosen account", async () => {
    await signedIn();
    const requests = serveIdentities([]);
    googleAccount.picks("google-id-token");
    await renderAt("/login-methods");

    await fireEvent.press(await screen.findByRole("button", { name: "Link Google" }));

    expect(await screen.findByText("Google is linked. You can log in with it now.")).toBeOnTheScreen();
    expect(await screen.findByRole("button", { name: "Unlink Google" })).toBeOnTheScreen();
    expect(requests).toEqual([{ method: "POST", path: "google", body: { idToken: "google-id-token" } }]);
  });

  it("links Apple with the authorization code so the API can redeem it", async () => {
    await signedIn();
    const requests = serveIdentities([]);
    appleAccount.approves({ idToken: "apple-id-token", authorizationCode: "apple-code" });
    await renderAt("/login-methods");

    await fireEvent.press(await screen.findByRole("button", { name: "Link Apple" }));

    expect(await screen.findByRole("button", { name: "Unlink Apple" })).toBeOnTheScreen();
    expect(requests[0]).toMatchObject({
      path: "apple",
      body: { idToken: "apple-id-token", authorizationCode: "apple-code" },
    });
  });

  it("unlinks an identity", async () => {
    await signedIn();
    const requests = serveIdentities([google, apple]);
    await renderAt("/login-methods");

    await fireEvent.press(await screen.findByRole("button", { name: "Unlink Apple" }));

    expect(await screen.findByText("Apple is unlinked.")).toBeOnTheScreen();
    expect(await screen.findByRole("button", { name: "Link Apple" })).toBeOnTheScreen();
    expect(requests).toEqual([{ method: "DELETE", path: APPLE_ID }]);
  });

  it("links an unlinked identity again from the confirmation", async () => {
    await signedIn();
    const requests = serveIdentities([google, apple]);
    appleAccount.approves({ idToken: "apple-id-token", authorizationCode: "apple-code" });
    await renderAt("/login-methods");
    await fireEvent.press(await screen.findByRole("button", { name: "Unlink Apple" }));

    await fireEvent.press(await screen.findByRole("button", { name: "Link again" }));

    expect(await screen.findByText("Apple is linked. You can log in with it now.")).toBeOnTheScreen();
    expect(requests.map(({ method, path }) => `${method} ${path}`)).toEqual([`DELETE ${APPLE_ID}`, "POST apple"]);
  });

  it("keeps the last way to log in linked and says why", async () => {
    await signedIn();
    serveIdentities([google]);
    server.use(
      http.delete(`${API}/me/identities/:id`, () =>
        HttpResponse.json({ type: "https://api.usedogear.com/problems/last-login-method" }, { status: 409 }),
      ),
    );
    await renderAt("/login-methods");

    await fireEvent.press(await screen.findByRole("button", { name: "Unlink Google" }));

    expect(
      await screen.findByText(
        "Google is the only way to log in to your account, so it stays linked. Link another way to log in first, or log out and set a password with “Forgot password?”.",
      ),
    ).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Unlink Google" })).toBeOnTheScreen();
  });

  it("says when the Google account already belongs to another Dogear account", async () => {
    await signedIn();
    serveIdentities([]);
    server.use(
      http.post(`${API}/me/identities/google`, () =>
        HttpResponse.json({ type: "https://api.usedogear.com/problems/identity-already-linked" }, { status: 409 }),
      ),
    );
    googleAccount.picks("google-id-token");
    await renderAt("/login-methods");

    await fireEvent.press(await screen.findByRole("button", { name: "Link Google" }));

    expect(
      await screen.findByText("This Google account is already linked to another Dogear account."),
    ).toBeOnTheScreen();
  });

  it("offers a retry when the ways to log in can’t be loaded", async () => {
    await signedIn();
    let fail = true;
    server.use(
      http.get(`${API}/me/identities`, () =>
        fail ? HttpResponse.json({}, { status: 500 }) : HttpResponse.json([google]),
      ),
    );
    await renderAt("/login-methods");

    expect(await screen.findByText("Couldn’t load your ways to log in.")).toBeOnTheScreen();
    fail = false;
    await fireEvent.press(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("button", { name: "Unlink Google" })).toBeOnTheScreen();
  });
});
