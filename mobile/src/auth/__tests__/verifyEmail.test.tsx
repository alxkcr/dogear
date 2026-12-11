import { act, fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { setItemAsync } from "../../../test/secureStore";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const tokens = { accessToken: "access-1", refreshToken: "refresh-1", tokenType: "Bearer", expiresIn: 900 };
const invalidLink = {
  type: "https://api.usedogear.com/problems/invalid-verification-link",
  title: "Invalid verification link",
  status: 400,
};

function signedIn() {
  return setItemAsync("dogear.session", JSON.stringify(tokens));
}

function serveAccount({ redeemable }: { redeemable: boolean }) {
  const redeemed: unknown[] = [];
  let emailVerified = false;
  server.use(
    http.get(`${API}/me`, () =>
      HttpResponse.json({ displayName: "Ada", email: "ada@example.com", emailVerified, favoriteGenres: [] }),
    ),
    http.post(`${API}/auth/verify-email`, async ({ request }) => {
      redeemed.push(await request.json());
      if (!redeemable) {
        return HttpResponse.json(invalidLink, { status: 400 });
      }
      emailVerified = true;
      return HttpResponse.json({ message: "Your email address is verified." });
    }),
  );
  return redeemed;
}

describe("opening a verification link in the app", () => {
  it("confirms the email, and the profile no longer asks for it", async () => {
    const redeemed = serveAccount({ redeemable: true });
    await signedIn();
    await renderAt("/verify-email?token=abc-123");

    expect(await screen.findByRole("header", { name: "Email confirmed" })).toBeOnTheScreen();
    expect(redeemed).toEqual([{ token: "abc-123" }]);

    await fireEvent.press(screen.getByRole("button", { name: "Open profile" }));

    expect(await screen.findByText("ada@example.com")).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Resend email" })).toBeNull();
  });

  it("confirms for a guest and leads on to the books", async () => {
    serveAccount({ redeemable: true });
    await renderAt("/verify-email?token=abc-123");

    expect(await screen.findByRole("header", { name: "Email confirmed" })).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Search books" })).toBeOnTheScreen();
  });

  it("explains a used or expired link and sends a new one", async () => {
    serveAccount({ redeemable: false });
    const resent: unknown[] = [];
    server.use(
      http.post(`${API}/auth/verify-email/resend`, async ({ request }) => {
        resent.push(await request.json());
        return new HttpResponse(null, { status: 202 });
      }),
    );
    await signedIn();
    await renderAt("/verify-email?token=used");

    expect(await screen.findByRole("header", { name: "This link doesn’t work" })).toBeOnTheScreen();
    expect(screen.getByText("It has expired or was already used.")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Open profile" })).toBeOnTheScreen();

    await fireEvent.press(await screen.findByRole("button", { name: "Resend email" }));

    expect(await screen.findByText("Email sent to ada@example.com.")).toBeOnTheScreen();
    expect(resent).toEqual([{ email: "ada@example.com" }]);
  });

  it("tells a signed-in reader whose email is already confirmed so", async () => {
    server.use(
      http.get(`${API}/me`, () =>
        HttpResponse.json({ displayName: "Ada", email: "ada@example.com", emailVerified: true, favoriteGenres: [] }),
      ),
      http.post(`${API}/auth/verify-email`, () => HttpResponse.json(invalidLink, { status: 400 })),
    );
    await signedIn();
    await renderAt("/verify-email?token=used");

    expect(
      await screen.findByText("It has expired or was already used. ada@example.com is already confirmed."),
    ).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Resend email" })).toBeNull();
  });

  it("asks a guest with a link that doesn’t work to log in for a new one", async () => {
    serveAccount({ redeemable: false });
    await renderAt("/verify-email?token=used");

    expect(await screen.findByRole("header", { name: "This link doesn’t work" })).toBeOnTheScreen();
    expect(
      screen.getByText("It has expired or was already used. Log in to send a new one from your profile."),
    ).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Log in" })).toBeOnTheScreen();
  });

  it("treats a link without a token as one that doesn’t work, without asking the API", async () => {
    const redeemed = serveAccount({ redeemable: true });
    await renderAt("/verify-email");

    expect(await screen.findByRole("header", { name: "This link doesn’t work" })).toBeOnTheScreen();
    expect(redeemed).toEqual([]);
  });

  it("offers another try when Dogear can’t be reached, and the same link then works", async () => {
    server.use(http.post(`${API}/auth/verify-email`, () => HttpResponse.error()));
    await renderAt("/verify-email?token=abc-123");

    expect(await screen.findByRole("header", { name: "Couldn’t confirm your email" })).toBeOnTheScreen();
    expect(screen.getByText("Can’t reach Dogear. Check your connection and try again.")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Search books" })).toBeOnTheScreen();

    const redeemed = serveAccount({ redeemable: true });
    await fireEvent.press(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("header", { name: "Email confirmed" })).toBeOnTheScreen();
    expect(redeemed).toEqual([{ token: "abc-123" }]);
  });

  it("speaks German", async () => {
    serveAccount({ redeemable: true });
    await act(() => i18n.changeLanguage("de"));
    await signedIn();
    await renderAt("/verify-email?token=abc-123");

    expect(await screen.findByRole("header", { name: "E-Mail-Adresse bestätigt" })).toBeOnTheScreen();
    expect(
      screen.getByText(
        "Du kannst jetzt Rezensionen schreiben und dein Konto wiederherstellen, falls du dein Passwort vergisst.",
      ),
    ).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Profil öffnen" })).toBeOnTheScreen();
  });
});
