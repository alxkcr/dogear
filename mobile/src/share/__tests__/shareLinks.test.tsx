import { fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import { Share } from "react-native";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { setItemAsync } from "../../../test/secureStore";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const DUNE_ID = "6f1c2a4e-0000-4000-8000-000000000001";
const ADA_ID = "1b9d6bcd-bbfd-4b2d-9b5d-ab8dfbbd4bed";
const tokens = { accessToken: "access-1", refreshToken: "refresh-1", tokenType: "Bearer", expiresIn: 900 };

const dune = {
  id: DUNE_ID,
  title: "Dune",
  authors: [{ id: "a1", name: "Frank Herbert" }],
  cover: { medium: "https://covers.test/dune-M.jpg" },
};

const shelved = (id: string, title: string, author: string) => ({
  book: { id, title, authors: [{ id: `${id}-a`, name: author }], cover: { medium: `https://covers.test/${id}.jpg` } },
  addedAt: "2026-03-01T10:00:00Z",
  updatedAt: "2026-03-02T10:00:00Z",
});

const publicAda = {
  displayName: "Ada",
  shelves: {
    WANT_TO_READ: [shelved("b3", "Middlemarch", "George Eliot")],
    READING: [shelved(DUNE_ID, "Dune", "Frank Herbert")],
    READ: [shelved("b2", "Emma", "Jane Austen")],
    DID_NOT_FINISH: [],
  },
  reviews: [],
  booksReadPerYear: [
    { year: 2026, booksRead: 12 },
    { year: 2025, booksRead: 1 },
  ],
};

let shared: Parameters<typeof Share.share>[0][];

beforeEach(() => {
  shared = [];
  jest.spyOn(Share, "share").mockImplementation(async (content) => {
    shared.push(content);
    return { action: Share.sharedAction, activityType: undefined };
  });
});

afterEach(() => {
  jest.restoreAllMocks();
});

function sharedLinks() {
  return shared.map((content) => ("url" in content && content.url ? content.url : content.message));
}

function servePublicProfile(profile: object = publicAda) {
  server.use(http.get(`${API}/profiles/${ADA_ID}`, () => HttpResponse.json(profile)));
}

describe("sharing a book", () => {
  it("shares the book's usedogear.com link", async () => {
    server.use(
      http.get(`${API}/books/${DUNE_ID}`, () => HttpResponse.json(dune)),
      http.get(`${API}/books/${DUNE_ID}/editions`, () =>
        HttpResponse.json({ content: [], page: { size: 20, number: 0, totalElements: 0, totalPages: 0 } }),
      ),
      http.get(`${API}/books/${DUNE_ID}/reviews`, () =>
        HttpResponse.json({ content: [], page: { size: 20, number: 0, totalElements: 0, totalPages: 0 } }),
      ),
    );
    await renderAt(`/books/${DUNE_ID}`);

    await fireEvent.press(await screen.findByRole("button", { name: "Share book" }));

    expect(sharedLinks()).toEqual([`https://usedogear.com/books/${DUNE_ID}`]);
  });
});

describe("a shared profile link", () => {
  it("opens the public profile with its shelves and the books read each year", async () => {
    servePublicProfile();
    await renderAt(`/u/${ADA_ID}`);

    expect(await screen.findByRole("header", { name: "Ada" })).toBeOnTheScreen();
    expect(screen.getByText("2026: 12 books read")).toBeOnTheScreen();
    expect(screen.getByText("2025: 1 book read")).toBeOnTheScreen();
    expect(screen.getByRole("header", { name: "Reading" })).toBeOnTheScreen();
    expect(screen.getByRole("header", { name: "Want to read" })).toBeOnTheScreen();
    expect(screen.getByRole("header", { name: "Read" })).toBeOnTheScreen();
    expect(screen.queryByRole("header", { name: "Didn’t finish" })).not.toBeOnTheScreen();
    expect(screen.getByRole("link", { name: /^Emma, Jane Austen/ })).toBeOnTheScreen();
  });

  it("works for guests and shares the profile's usedogear.com link", async () => {
    servePublicProfile();
    await renderAt(`/u/${ADA_ID}`);

    await fireEvent.press(await screen.findByRole("button", { name: "Share profile" }));

    expect(sharedLinks()).toEqual([`https://usedogear.com/u/${ADA_ID}`]);
  });

  it("opens a book from a shelf", async () => {
    servePublicProfile();
    server.use(http.get(`${API}/books/b2`, () => HttpResponse.json({ ...dune, id: "b2", title: "Emma" })));
    await renderAt(`/u/${ADA_ID}`);

    await fireEvent.press(await screen.findByRole("link", { name: /^Emma, Jane Austen/ }));

    expect(await screen.findByRole("header", { name: "Emma" })).toBeOnTheScreen();
  });

  it("says when a profile is private or unknown", async () => {
    server.use(
      http.get(`${API}/profiles/${ADA_ID}`, () =>
        HttpResponse.json({ type: "https://api.usedogear.com/problems/profile-not-found", status: 404 }, { status: 404 }),
      ),
    );
    await renderAt(`/u/${ADA_ID}`);

    expect(await screen.findByText("This profile isn’t public")).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Share profile" })).not.toBeOnTheScreen();
  });

  it("offers another try when the profile can't be loaded", async () => {
    let calls = 0;
    server.use(
      http.get(`${API}/profiles/${ADA_ID}`, () => {
        calls += 1;
        return calls === 1 ? HttpResponse.json({ status: 500 }, { status: 500 }) : HttpResponse.json(publicAda);
      }),
    );
    await renderAt(`/u/${ADA_ID}`);

    await fireEvent.press(await screen.findByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("header", { name: "Ada" })).toBeOnTheScreen();
  });

  it("says when nothing is on the shelves yet", async () => {
    servePublicProfile({ displayName: "Ada", shelves: {}, reviews: [], booksReadPerYear: [{ year: 2026, booksRead: 0 }] });
    await renderAt(`/u/${ADA_ID}`);

    expect(await screen.findByText("No books on these shelves yet.")).toBeOnTheScreen();
  });

  it("speaks German", async () => {
    await i18n.changeLanguage("de");
    servePublicProfile();
    await renderAt(`/u/${ADA_ID}`);

    expect(await screen.findByText("2026: 12 Bücher gelesen")).toBeOnTheScreen();
    expect(screen.getByRole("header", { name: "Lese ich gerade" })).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Profil teilen" })).toBeOnTheScreen();
  });
});

describe("the reader's own public profile", () => {
  async function signedInWith(visibility: "PUBLIC" | "PRIVATE") {
    server.use(
      http.get(`${API}/me`, () =>
        HttpResponse.json({ id: ADA_ID, displayName: "Ada", email: "ada@example.com", emailVerified: true, visibility }),
      ),
    );
    await setItemAsync("dogear.session", JSON.stringify(tokens));
    await renderAt("/profile");
  }

  it("is one tap away from the Profile tab once public", async () => {
    servePublicProfile();
    await signedInWith("PUBLIC");

    await fireEvent.press(await screen.findByRole("link", { name: "View public profile" }));

    expect(await screen.findByRole("button", { name: "Share profile" })).toBeOnTheScreen();
  });

  it("is not offered while the profile is private", async () => {
    await signedInWith("PRIVATE");

    expect(await screen.findByRole("switch", { name: "Public profile" })).toBeOnTheScreen();
    expect(screen.queryByRole("link", { name: "View public profile" })).not.toBeOnTheScreen();
  });
});
