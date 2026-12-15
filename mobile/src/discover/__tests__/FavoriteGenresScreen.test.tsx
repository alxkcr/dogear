import { act, fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { setItemAsync } from "../../../test/secureStore";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const DUNE_ID = "6f1c2a4e-0000-4000-8000-000000000001";
const tokens = { accessToken: "access-1", refreshToken: "refresh-1", tokenType: "Bearer", expiresIn: 900 };
const profile = { displayName: "Ada", email: "ada@example.com", emailVerified: false, favoriteGenres: [] };
const dune = { id: DUNE_ID, title: "Dune", authors: [{ name: "Frank Herbert" }], genres: [], subjects: [] };
const noPage = { content: [], page: { size: 20, number: 0, totalElements: 0, totalPages: 0 } };

function serveAccount() {
  const saved: unknown[] = [];
  server.use(
    http.post(`${API}/auth/register`, () => new HttpResponse(null, { status: 200 })),
    http.post(`${API}/auth/login`, () => HttpResponse.json(tokens)),
    http.get(`${API}/me`, () => HttpResponse.json(profile)),
    http.patch(`${API}/me`, async ({ request }) => {
      const body = (await request.json()) as { favoriteGenres: string[] };
      saved.push(body);
      return HttpResponse.json({ ...profile, favoriteGenres: body.favoriteGenres });
    }),
  );
  return saved;
}

async function createAccount() {
  await fireEvent.changeText(screen.getByLabelText("Name"), "Ada");
  await fireEvent.changeText(screen.getByLabelText("Email"), "ada@example.com");
  await fireEvent.changeText(screen.getByLabelText("Password"), "quiet-lantern-47");
  await fireEvent.press(screen.getByRole("button", { name: "Create account" }));
}

async function signedIn() {
  await setItemAsync("dogear.session", JSON.stringify(tokens));
}

describe("favorite genres after sign-up", () => {
  it("asks a new reader for favorite genres, saves them and opens Discover with recommendations", async () => {
    const saved = serveAccount();
    server.use(
      http.get(`${API}/me/recommendations`, () =>
        HttpResponse.json({
          content: [{ id: "b1", title: "Verses of Lumen", authors: [{ name: "Ione Tamsk" }], genres: ["POETRY"] }],
          page: { size: 20, number: 0, totalElements: 1, totalPages: 1 },
        }),
      ),
    );
    await renderAt("/sign-in?mode=signUp");
    await createAccount();

    expect(await screen.findByRole("header", { name: "Pick your favorite genres" })).toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("checkbox", { name: "Fantasy" }));
    await fireEvent.press(screen.getByRole("checkbox", { name: "Poetry" }));
    await fireEvent.press(screen.getByRole("checkbox", { name: "Horror" }));
    await fireEvent.press(screen.getByRole("checkbox", { name: "Horror" }));
    expect(screen.getByRole("checkbox", { name: "Poetry" })).toBeChecked();
    expect(screen.getByRole("checkbox", { name: "Horror" })).not.toBeChecked();
    await fireEvent.press(screen.getByRole("button", { name: "Save genres" }));

    expect(await screen.findByRole("link", { name: "Verses of Lumen, Ione Tamsk" })).toBeOnTheScreen();
    expect(screen.getByRole("header", { name: "Discover" })).toBeOnTheScreen();
    expect(saved).toEqual([{ favoriteGenres: ["FANTASY", "POETRY"] }]);
  });

  it("can be skipped, and still finishes shelving the book the reader signed up for", async () => {
    const saved = serveAccount();
    const shelved: unknown[] = [];
    server.use(
      http.get(`${API}/books/${DUNE_ID}`, () => HttpResponse.json(dune)),
      http.get(`${API}/books/${DUNE_ID}/editions`, () => HttpResponse.json(noPage)),
      http.get(`${API}/me/shelf/${DUNE_ID}`, () => HttpResponse.json({}, { status: 404 })),
      http.post(`${API}/me/shelf`, async ({ request }) => {
        shelved.push(await request.json());
        return HttpResponse.json({ status: "WANT_TO_READ", book: dune }, { status: 201 });
      }),
    );
    await renderAt(`/books/${DUNE_ID}`);
    await fireEvent.press(await screen.findByRole("button", { name: "Want to read" }));
    await fireEvent.press(await screen.findByRole("button", { name: "Create account" }));
    await createAccount();

    await fireEvent.press(await screen.findByRole("button", { name: "Skip for now" }));

    expect(await screen.findByText("On your shelf: Want to read")).toBeOnTheScreen();
    expect(screen.getByRole("header", { name: "Dune" })).toBeOnTheScreen();
    expect(shelved).toEqual([{ bookId: DUNE_ID, status: "WANT_TO_READ" }]);
    expect(saved).toEqual([]);
  });

  it("saves the genres and returns to the book the reader signed up for", async () => {
    const saved = serveAccount();
    server.use(
      http.get(`${API}/books/${DUNE_ID}`, () => HttpResponse.json(dune)),
      http.get(`${API}/books/${DUNE_ID}/editions`, () => HttpResponse.json(noPage)),
      http.get(`${API}/me/shelf/${DUNE_ID}`, () => HttpResponse.json({}, { status: 404 })),
      http.post(`${API}/me/shelf`, () => HttpResponse.json({ status: "WANT_TO_READ", book: dune }, { status: 201 })),
    );
    await renderAt(`/books/${DUNE_ID}`);
    await fireEvent.press(await screen.findByRole("button", { name: "Want to read" }));
    await fireEvent.press(await screen.findByRole("button", { name: "Create account" }));
    await createAccount();

    await fireEvent.press(await screen.findByRole("checkbox", { name: "Science fiction" }));
    await fireEvent.press(screen.getByRole("button", { name: "Save genres" }));

    expect(await screen.findByText("On your shelf: Want to read")).toBeOnTheScreen();
    expect(screen.getByRole("header", { name: "Dune" })).toBeOnTheScreen();
    expect(screen.queryByRole("header", { name: "Discover" })).not.toBeOnTheScreen();
    expect(saved).toEqual([{ favoriteGenres: ["SCIENCE_FICTION"] }]);
  });

  it("does not ask after logging in to an existing account", async () => {
    serveAccount();
    await renderAt("/profile");
    await fireEvent.press(await screen.findByRole("button", { name: "Log in" }));
    await fireEvent.changeText(screen.getByLabelText("Email"), "ada@example.com");
    await fireEvent.changeText(screen.getByLabelText("Password"), "quiet-lantern-47");
    await fireEvent.press(screen.getByRole("button", { name: "Log in" }));

    expect(await screen.findByText("ada@example.com")).toBeOnTheScreen();
    expect(screen.queryByText("Pick your favorite genres")).not.toBeOnTheScreen();
  });

  it("asks for at least one genre before saving", async () => {
    await signedIn();
    const saved = serveAccount();
    await renderAt("/favorite-genres");

    await fireEvent.press(screen.getByRole("button", { name: "Save genres" }));

    expect(await screen.findByText("Pick at least one genre, or skip for now.")).toBeOnTheScreen();
    expect(saved).toEqual([]);
  });

  it("keeps the picked genres when saving fails, and saves on the next try", async () => {
    await signedIn();
    let fail = true;
    const saved: unknown[] = [];
    server.use(
      http.get(`${API}/me/recommendations`, () => HttpResponse.json(noPage)),
      http.patch(`${API}/me`, async ({ request }) => {
        if (fail) {
          return new HttpResponse(null, { status: 503 });
        }
        saved.push(await request.json());
        return HttpResponse.json({ ...profile, favoriteGenres: ["TRAVEL"] });
      }),
    );
    await renderAt("/favorite-genres");
    await fireEvent.press(screen.getByRole("checkbox", { name: "Travel" }));
    await fireEvent.press(screen.getByRole("button", { name: "Save genres" }));

    expect(await screen.findByText("Couldn’t save your genres. Check your connection and try again.")).toBeOnTheScreen();
    expect(screen.getByRole("checkbox", { name: "Travel" })).toBeChecked();

    fail = false;
    await fireEvent.press(screen.getByRole("button", { name: "Save genres" }));

    expect(await screen.findByRole("header", { name: "Discover" })).toBeOnTheScreen();
    expect(saved).toEqual([{ favoriteGenres: ["TRAVEL"] }]);
  });

  it("speaks German", async () => {
    await act(async () => {
      await i18n.changeLanguage("de");
    });
    await signedIn();
    await renderAt("/favorite-genres");

    expect(screen.getByRole("header", { name: "Wähl deine Lieblingsgenres" })).toBeOnTheScreen();
    expect(screen.getByRole("checkbox", { name: "Krimi" })).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Genres speichern" })).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Vorerst überspringen" })).toBeOnTheScreen();
  });
});
