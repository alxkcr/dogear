import { fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { peekSecureStore, setItemAsync } from "../../../test/secureStore";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const tokens = { accessToken: "access-1", refreshToken: "refresh-1", tokenType: "Bearer", expiresIn: 900 };

function serveProfile(emailVerified: boolean) {
  server.use(
    http.get(`${API}/me`, ({ request }) =>
      request.headers.get("Authorization") === "Bearer access-1"
        ? HttpResponse.json({ displayName: "Ada", email: "ada@example.com", emailVerified, favoriteGenres: [] })
        : HttpResponse.json({}, { status: 401 }),
    ),
  );
}

async function fill(label: string, value: string) {
  await fireEvent.changeText(screen.getByLabelText(label), value);
}

describe("account", () => {
  it("creates an account from the profile tab and offers to resend the confirmation email", async () => {
    serveProfile(false);
    const registered: unknown[] = [];
    const resent: unknown[] = [];
    server.use(
      http.post(`${API}/auth/register`, async ({ request }) => {
        registered.push(await request.json());
        return new HttpResponse(null, { status: 200 });
      }),
      http.post(`${API}/auth/login`, () => HttpResponse.json(tokens)),
      http.post(`${API}/auth/verify-email/resend`, async ({ request }) => {
        resent.push(await request.json());
        return new HttpResponse(null, { status: 202 });
      }),
    );
    await renderAt("/profile");

    await fireEvent.press(await screen.findByRole("button", { name: "Log in" }));
    await fireEvent.press(await screen.findByRole("button", { name: "Create account" }));
    await fill("Name", "Ada");
    await fill("Email", " ada@example.com ");
    await fill("Password", "quiet-lantern-47");
    await fireEvent.press(screen.getByRole("button", { name: "Create account" }));
    await fireEvent.press(await screen.findByRole("button", { name: "Skip for now" }));

    expect(await screen.findByText("ada@example.com")).toBeOnTheScreen();
    expect(registered).toEqual([{ displayName: "Ada", email: "ada@example.com", password: "quiet-lantern-47" }]);
    expect(screen.getByText("Confirm your email to write reviews and recover your account later.")).toBeOnTheScreen();

    await fireEvent.press(screen.getByRole("button", { name: "Resend email" }));

    expect(await screen.findByText("Email sent to ada@example.com.")).toBeOnTheScreen();
    expect(resent).toEqual([{ email: "ada@example.com" }]);
  });

  it("shows no banner once the email is confirmed, and logs out", async () => {
    serveProfile(true);
    const loggedOut: unknown[] = [];
    server.use(
      http.post(`${API}/auth/logout`, async ({ request }) => {
        loggedOut.push(await request.json());
        return new HttpResponse(null, { status: 204 });
      }),
    );
    await setItemAsync("dogear.session", JSON.stringify(tokens));
    await renderAt("/profile");

    expect(await screen.findByText("ada@example.com")).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Resend email" })).toBeNull();

    await fireEvent.press(screen.getByRole("button", { name: "Log out" }));

    expect(await screen.findByRole("button", { name: "Log in" })).toBeOnTheScreen();
    expect(loggedOut).toEqual([{ refreshToken: "refresh-1" }]);
    expect(peekSecureStore("dogear.session")).toBeNull();
  });

  it("asks a guest to log in on the shelf tab", async () => {
    await renderAt("/shelf");

    expect(await screen.findByText("Keep a shelf")).toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("button", { name: "Log in" }));

    expect(await screen.findByLabelText("Email")).toBeOnTheScreen();
  });
});

describe("problems", () => {
  it("explains a rejected password in plain German", async () => {
    await i18n.changeLanguage("de");
    server.use(
      http.post(`${API}/auth/register`, () =>
        HttpResponse.json(
          {
            type: "https://api.usedogear.com/problems/validation",
            status: 400,
            errors: [{ field: "password", message: "is too common" }],
          },
          { status: 400 },
        ),
      ),
    );
    await renderAt("/sign-in?mode=signUp");

    await fill("Name", "Ada");
    await fill("E-Mail-Adresse", "ada@example.com");
    await fill("Passwort", "password1234");
    await fireEvent.press(screen.getByRole("button", { name: "Konto erstellen" }));

    expect(
      await screen.findByText("Dieses Passwort ist zu verbreitet. Wähl eins, das schwerer zu erraten ist."),
    ).toBeOnTheScreen();
  });

  it("says when to try again after too many log-in attempts", async () => {
    server.use(
      http.post(`${API}/auth/login`, () =>
        HttpResponse.json({ status: 429 }, { status: 429, headers: { "Retry-After": "90" } }),
      ),
    );
    await renderAt("/sign-in");

    await fill("Email", "ada@example.com");
    await fill("Password", "quiet-lantern-47");
    await fireEvent.press(screen.getByRole("button", { name: "Log in" }));

    expect(await screen.findByText("Too many attempts. Try again in 2 minutes.")).toBeOnTheScreen();
  });

  it("says in German that the email and password don’t match", async () => {
    await i18n.changeLanguage("de");
    server.use(
      http.post(`${API}/auth/login`, () =>
        HttpResponse.json({ type: "https://api.usedogear.com/problems/invalid-credentials" }, { status: 401 }),
      ),
    );
    await renderAt("/sign-in");

    await fill("E-Mail-Adresse", "ada@example.com");
    await fill("Passwort", "wrong-password-1");
    await fireEvent.press(screen.getByRole("button", { name: "Anmelden" }));

    expect(
      await screen.findByText(
        "E-Mail-Adresse und Passwort passen nicht zusammen. Prüf beides oder setz dein Passwort zurück.",
      ),
    ).toBeOnTheScreen();
  });
});

describe("forgot password", () => {
  it("requests a reset link from the log-in screen", async () => {
    const requested: unknown[] = [];
    server.use(
      http.post(`${API}/auth/password-reset`, async ({ request }) => {
        requested.push(await request.json());
        return new HttpResponse(null, { status: 202 });
      }),
    );
    await renderAt("/sign-in");

    await fireEvent.press(screen.getByRole("button", { name: "Forgot password?" }));
    await fill("Email", "ada@example.com");
    await fireEvent.press(screen.getByRole("button", { name: "Send reset link" }));

    expect(
      await screen.findByText(
        "Check your inbox. If ada@example.com belongs to an account, a reset link is on its way. It works for 24 hours.",
      ),
    ).toBeOnTheScreen();
    expect(requested).toEqual([{ email: "ada@example.com" }]);
  });
});
