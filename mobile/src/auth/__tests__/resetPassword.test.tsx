import { act, fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const tokens = { accessToken: "access-1", refreshToken: "refresh-1", tokenType: "Bearer", expiresIn: 900 };
const invalidLink = {
  type: "https://api.usedogear.com/problems/invalid-reset-link",
  title: "Invalid reset link",
  status: 400,
};
const invalidCredentials = {
  type: "https://api.usedogear.com/problems/invalid-credentials",
  title: "Invalid credentials",
  status: 401,
};

type Account = { confirmed: unknown[]; loggedIn: unknown[] };

function serveAccount({ redeemable = true, email = "ada@example.com" } = {}): Account {
  const account: Account = { confirmed: [], loggedIn: [] };
  let password = "old password";
  server.use(
    http.post(`${API}/auth/password-reset/confirm`, async ({ request }) => {
      const body = (await request.json()) as { token: string; newPassword: string };
      account.confirmed.push(body);
      if (!redeemable) {
        return HttpResponse.json(invalidLink, { status: 400 });
      }
      redeemable = false;
      password = body.newPassword;
      return HttpResponse.json({ message: "Your password is changed. Log in with your new password." });
    }),
    http.post(`${API}/auth/login`, async ({ request }) => {
      const body = (await request.json()) as { email: string; password: string };
      account.loggedIn.push(body);
      return body.email === email && body.password === password
        ? HttpResponse.json(tokens)
        : HttpResponse.json(invalidCredentials, { status: 401 });
    }),
    http.get(`${API}/me`, ({ request }) =>
      request.headers.get("Authorization") === "Bearer access-1"
        ? HttpResponse.json({ displayName: "Ada", email, emailVerified: true, favoriteGenres: [] })
        : HttpResponse.json({}, { status: 401 }),
    ),
  );
  return account;
}

async function fill(label: string, value: string) {
  await fireEvent.changeText(screen.getByLabelText(label), value);
}

async function choose(email: string, newPassword: string) {
  await fill("Email", email);
  await fill("New password", newPassword);
  await fireEvent.press(screen.getByRole("button", { name: "Save new password" }));
}

describe("opening a reset link in the app", () => {
  it("sets the new password and logs the reader in", async () => {
    const account = serveAccount();
    await renderAt("/reset-password?token=abc-123");

    expect(await screen.findByRole("header", { name: "Choose a new password" })).toBeOnTheScreen();
    await choose("ada@example.com", "purple elephant marmalade");

    expect(await screen.findByRole("header", { name: "New password saved" })).toBeOnTheScreen();
    expect(account.confirmed).toEqual([{ token: "abc-123", newPassword: "purple elephant marmalade" }]);
    expect(account.loggedIn).toEqual([{ email: "ada@example.com", password: "purple elephant marmalade" }]);

    await fireEvent.press(screen.getByRole("button", { name: "Open profile" }));

    expect(await screen.findByText("ada@example.com")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Log out" })).toBeOnTheScreen();
  });

  it("checks the fields before asking Dogear", async () => {
    const account = serveAccount();
    await renderAt("/reset-password?token=abc-123");

    await choose("ada", "short");

    expect(await screen.findByText("Enter an email address like name@example.com.")).toBeOnTheScreen();
    expect(screen.getByText("Choose a password with at least 12 characters.")).toBeOnTheScreen();
    expect(account.confirmed).toEqual([]);
  });

  it("explains a password Dogear refuses, and the same link then works", async () => {
    const account = serveAccount();
    server.use(
      http.post(
        `${API}/auth/password-reset/confirm`,
        () =>
          HttpResponse.json(
            {
              type: "https://api.usedogear.com/problems/validation",
              status: 400,
              errors: [{ field: "newPassword", message: "is too common" }],
            },
            { status: 400 },
          ),
        { once: true },
      ),
    );
    await renderAt("/reset-password?token=abc-123");

    await choose("ada@example.com", "password1234");

    expect(
      await screen.findByText("This password is too common. Choose one that’s harder to guess."),
    ).toBeOnTheScreen();

    await choose("ada@example.com", "purple elephant marmalade");

    expect(await screen.findByRole("header", { name: "New password saved" })).toBeOnTheScreen();
    expect(account.confirmed).toEqual([{ token: "abc-123", newPassword: "purple elephant marmalade" }]);
  });

  it("explains a used or expired link and asks for a new one", async () => {
    serveAccount({ redeemable: false });
    await renderAt("/reset-password?token=used");

    await choose("ada@example.com", "purple elephant marmalade");

    expect(await screen.findByRole("header", { name: "This link doesn’t work" })).toBeOnTheScreen();
    expect(screen.getByText("It has expired or was already used. Ask for a new one.")).toBeOnTheScreen();

    await fireEvent.press(screen.getByRole("button", { name: "Ask for a new link" }));

    expect(await screen.findByRole("header", { name: "Reset password" })).toBeOnTheScreen();
  });

  it("treats a link without a token as one that doesn’t work", async () => {
    const account = serveAccount();
    await renderAt("/reset-password");

    expect(await screen.findByRole("header", { name: "This link doesn’t work" })).toBeOnTheScreen();
    expect(screen.queryByLabelText("New password")).toBeNull();
    expect(account.confirmed).toEqual([]);
  });

  it("keeps the new password when the email doesn’t match, and offers to log in", async () => {
    serveAccount();
    await renderAt("/reset-password?token=abc-123");

    await choose("ada@exampel.com", "purple elephant marmalade");

    expect(await screen.findByRole("header", { name: "New password saved" })).toBeOnTheScreen();
    expect(screen.getByText("Log in with your email and the new password.")).toBeOnTheScreen();

    await fireEvent.press(screen.getByRole("button", { name: "Log in" }));

    expect(await screen.findByLabelText("Password")).toBeOnTheScreen();
  });

  it("keeps the input when Dogear can’t be reached, and the link then works", async () => {
    server.use(http.post(`${API}/auth/password-reset/confirm`, () => HttpResponse.error()));
    await renderAt("/reset-password?token=abc-123");

    await choose("ada@example.com", "purple elephant marmalade");

    expect(await screen.findByText("Can’t reach Dogear. Check your connection and try again.")).toBeOnTheScreen();
    expect(screen.getByLabelText("Email").props.value).toBe("ada@example.com");

    serveAccount();
    await fireEvent.press(screen.getByRole("button", { name: "Save new password" }));

    expect(await screen.findByRole("header", { name: "New password saved" })).toBeOnTheScreen();
  });

  it("speaks German", async () => {
    serveAccount();
    await act(() => i18n.changeLanguage("de"));
    await renderAt("/reset-password?token=abc-123");

    expect(await screen.findByRole("header", { name: "Neues Passwort festlegen" })).toBeOnTheScreen();
    await fill("E-Mail-Adresse", "ada@example.com");
    await fill("Neues Passwort", "purple elephant marmalade");
    await fireEvent.press(screen.getByRole("button", { name: "Neues Passwort speichern" }));

    expect(await screen.findByRole("header", { name: "Neues Passwort gespeichert" })).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Profil öffnen" })).toBeOnTheScreen();
  });
});
