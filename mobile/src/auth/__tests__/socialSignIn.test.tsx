import { fireEvent, screen, waitFor } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import { createHash } from "node:crypto";
import i18n from "../../i18n";
import { appleAccount } from "../../../test/appleAuthentication";
import { googleAccount } from "../../../test/googleSignIn";
import { renderAt } from "../../../test/render";
import { peekSecureStore } from "../../../test/secureStore";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const tokens = { accessToken: "access-1", refreshToken: "refresh-1", tokenType: "Bearer", expiresIn: 900 };
const profile = { displayName: "Ada", email: "ada@example.com", emailVerified: true, favoriteGenres: ["FANTASY"] };

function serveGoogle() {
  const posted: unknown[] = [];
  server.use(
    http.post(`${API}/auth/oauth/google`, async ({ request }) => {
      posted.push(await request.json());
      return HttpResponse.json(tokens);
    }),
    http.get(`${API}/me`, () => HttpResponse.json(profile)),
  );
  return posted;
}

describe("Google sign-in", () => {
  it("logs in with the ID token from the chosen Google account", async () => {
    const posted = serveGoogle();
    googleAccount.picks("google-id-token");
    await renderAt("/profile");
    await fireEvent.press(await screen.findByRole("button", { name: "Log in" }));

    await fireEvent.press(await screen.findByRole("button", { name: "Continue with Google" }));

    expect(await screen.findByRole("header", { name: "Ada" })).toBeOnTheScreen();
    expect(posted).toEqual([{ idToken: "google-id-token" }]);
    expect(JSON.parse(peekSecureStore("dogear.session") ?? "{}")).toMatchObject({ refreshToken: "refresh-1" });
  });
});

describe("while a provider login runs", () => {
  it("marks the provider buttons busy and ignores further presses", async () => {
    let finish = () => {};
    const posted: unknown[] = [];
    server.use(
      http.post(`${API}/auth/oauth/google`, async ({ request }) => {
        posted.push(await request.json());
        await new Promise<void>((resolve) => {
          finish = resolve;
        });
        return HttpResponse.json(tokens);
      }),
      http.get(`${API}/me`, () => HttpResponse.json(profile)),
    );
    googleAccount.picks("google-id-token");
    await renderAt("/sign-in");
    await fireEvent.press(await screen.findByRole("button", { name: "Continue with Google" }));

    try {
      await waitFor(() => expect(posted).toHaveLength(1));
      expect(screen.getByRole("button", { name: "Continue with Google" })).toBeBusy();
      expect(screen.getByRole("button", { name: "Continue with Google" })).toBeDisabled();
      await fireEvent.press(screen.getByRole("button", { name: "Continue with Apple" }));
      expect(appleAccount.requests).toEqual([]);
    } finally {
      finish();
    }
  });
});

describe("when Google sign-in does not go through", () => {
  it("stays on the sign-in screen when the reader cancels", async () => {
    const posted = serveGoogle();
    googleAccount.cancels();
    await renderAt("/sign-in");

    await fireEvent.press(await screen.findByRole("button", { name: "Continue with Google" }));

    expect(googleAccount.signIns).toBe(1);
    expect(screen.getByRole("header", { name: "Log in" })).toBeOnTheScreen();
    expect(screen.queryByRole("alert")).toBeNull();
    expect(posted).toEqual([]);
  });

  it("says so when Google fails on the device", async () => {
    googleAccount.fails();
    await renderAt("/sign-in");

    await fireEvent.press(await screen.findByRole("button", { name: "Continue with Google" }));

    expect(
      await screen.findByText("Couldn’t log in with Google. Try again, or use your email and password."),
    ).toBeOnTheScreen();
  });

  it("says so when Dogear rejects the Google ID token", async () => {
    server.use(
      http.post(`${API}/auth/oauth/google`, () =>
        HttpResponse.json({ type: "https://api.usedogear.com/problems/invalid-id-token" }, { status: 401 }),
      ),
    );
    googleAccount.picks("expired-token");
    await renderAt("/sign-in");

    await fireEvent.press(await screen.findByRole("button", { name: "Continue with Google" }));

    expect(await screen.findByText("Dogear couldn’t confirm your Google login. Try again.")).toBeOnTheScreen();
    expect(peekSecureStore("dogear.session")).toBeNull();
  });

  it("explains how to link Google when its email is unconfirmed and belongs to an account", async () => {
    server.use(
      http.post(`${API}/auth/oauth/google`, () =>
        HttpResponse.json({ type: "https://api.usedogear.com/problems/unverified-provider-email" }, { status: 403 }),
      ),
    );
    googleAccount.picks("google-id-token");
    await renderAt("/sign-in");
    await i18n.changeLanguage("de");

    await fireEvent.press(await screen.findByRole("button", { name: "Weiter mit Google" }));

    expect(
      await screen.findByText(
        "Google hat die E-Mail-Adresse dieses Kontos nicht bestätigt. Darum öffnet es nicht das Dogear-Konto mit dieser Adresse. Melde dich mit E-Mail-Adresse und Passwort an und verknüpfe Google dann unter „Anmeldemethoden“.",
      ),
    ).toBeOnTheScreen();
  });
});

describe("Apple sign-in", () => {
  it("sends the ID token, the authorization code and the nonce Apple signed, then asks a new reader for genres", async () => {
    const posted: Record<string, string>[] = [];
    server.use(
      http.post(`${API}/auth/oauth/apple`, async ({ request }) => {
        posted.push((await request.json()) as Record<string, string>);
        return HttpResponse.json(tokens);
      }),
      http.get(`${API}/me`, () => HttpResponse.json({ ...profile, favoriteGenres: [] })),
    );
    appleAccount.approves({ idToken: "apple-id-token", authorizationCode: "apple-code", givenName: "Ada", familyName: "Lovelace" });
    await renderAt("/profile");
    await fireEvent.press(await screen.findByRole("button", { name: "Log in" }));

    await fireEvent.press(await screen.findByRole("button", { name: "Continue with Apple" }));

    expect(await screen.findByRole("header", { name: "Pick your favorite genres" })).toBeOnTheScreen();
    expect(posted).toHaveLength(1);
    const body = posted[0] ?? {};
    expect(body).toMatchObject({ idToken: "apple-id-token", authorizationCode: "apple-code", name: "Ada Lovelace" });
    expect(body.nonce).toMatch(/^[0-9a-f]{64}$/);
    expect(appleAccount.requests[0]?.nonce).toBe(createHash("sha256").update(body.nonce ?? "").digest("hex"));
  });

  it("says so when Dogear can’t redeem Apple’s authorization code", async () => {
    server.use(
      http.post(`${API}/auth/oauth/apple`, () =>
        HttpResponse.json({ type: "https://api.usedogear.com/problems/invalid-authorization-code" }, { status: 401 }),
      ),
    );
    appleAccount.approves({ idToken: "apple-id-token", authorizationCode: "used-code" });
    await renderAt("/sign-in");

    await fireEvent.press(await screen.findByRole("button", { name: "Continue with Apple" }));

    expect(await screen.findByText("Dogear couldn’t confirm your Apple login. Try again.")).toBeOnTheScreen();
    expect(peekSecureStore("dogear.session")).toBeNull();
  });

  it("says so when Apple can’t be reached", async () => {
    server.use(
      http.post(`${API}/auth/oauth/apple`, () =>
        HttpResponse.json({ type: "https://api.usedogear.com/problems/provider-unavailable" }, { status: 503 }),
      ),
    );
    appleAccount.approves({ idToken: "apple-id-token", authorizationCode: "apple-code" });
    await renderAt("/sign-in");

    await fireEvent.press(await screen.findByRole("button", { name: "Continue with Apple" }));

    expect(
      await screen.findByText(
        "Logging in with Apple isn’t available right now. Try again later, or use your email and password.",
      ),
    ).toBeOnTheScreen();
  });

  it("offers no Apple button where Sign in with Apple is unavailable", async () => {
    appleAccount.unavailable();
    await renderAt("/sign-in");

    expect(await screen.findByRole("button", { name: "Continue with Google" })).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Continue with Apple" })).toBeNull();
  });
});
