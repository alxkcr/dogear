import { act, fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const HERBERT_ID = "6f1c2a4e-0000-4000-8000-0000000000a1";

const herbert = {
  id: HERBERT_ID,
  openLibraryKey: "/authors/OL79034A",
  name: "Frank Herbert",
  bio: "Franklin Patrick Herbert Jr. was an American science fiction author.",
  birthDate: "8 October 1920",
  deathDate: "11 February 1986",
};

function books(titles: string[], number = 0, totalPages = 1) {
  return {
    content: titles.map((title) => ({
      id: `id-${title}`,
      title,
      authors: [{ id: HERBERT_ID, name: "Frank Herbert" }],
      firstPublishYear: 1965,
    })),
    page: { size: titles.length, number, totalElements: titles.length * totalPages, totalPages },
  };
}

function serveHerbert(pages: string[][] = [["Dune", "Dune Messiah"]]) {
  server.use(
    http.get(`${API}/authors/${HERBERT_ID}`, () => HttpResponse.json(herbert)),
    http.get(`${API}/authors/${HERBERT_ID}/books`, ({ request }) => {
      const page = Number(new URL(request.url).searchParams.get("page"));
      return HttpResponse.json(books(pages[page] ?? [], page, pages.length));
    }),
  );
}

describe("AuthorScreen", () => {
  it("shows the author with their books", async () => {
    serveHerbert();
    await renderAt(`/author/${HERBERT_ID}`);

    expect(await screen.findByRole("header", { name: "Frank Herbert" })).toBeOnTheScreen();
    expect(screen.getByText("8 October 1920 – 11 February 1986")).toBeOnTheScreen();
    expect(screen.getByText(/American science fiction author/)).toBeOnTheScreen();
    expect(await screen.findByRole("link", { name: "Dune, Frank Herbert · 1965" })).toBeOnTheScreen();
    expect(screen.getByRole("link", { name: "Dune Messiah, Frank Herbert · 1965" })).toBeOnTheScreen();
  });

  it("loads the next page of books at the end of the list", async () => {
    serveHerbert([["Dune"], ["Children of Dune"]]);
    await renderAt(`/author/${HERBERT_ID}`);
    await screen.findByRole("link", { name: "Dune, Frank Herbert · 1965" });

    await fireEvent(screen.getByTestId("book-list"), "onEndReached");

    expect(await screen.findByRole("link", { name: "Children of Dune, Frank Herbert · 1965" })).toBeOnTheScreen();
  });

  it("says when the catalog has no books by the author", async () => {
    serveHerbert([[]]);
    await renderAt(`/author/${HERBERT_ID}`);

    expect(await screen.findByText("No books by Frank Herbert yet")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Search books" })).toBeOnTheScreen();
  });

  it("says when an author doesn't exist", async () => {
    server.use(
      http.get(`${API}/authors/:id`, () => new HttpResponse(null, { status: 404 })),
      http.get(`${API}/authors/:id/books`, () => new HttpResponse(null, { status: 404 })),
    );
    await renderAt(`/author/${HERBERT_ID}`);

    expect(await screen.findByText("Couldn’t find this author")).toBeOnTheScreen();
  });

  it("shows an error with a retry that recovers", async () => {
    let fail = true;
    serveHerbert();
    server.use(
      http.get(`${API}/authors/${HERBERT_ID}`, () =>
        fail ? new HttpResponse(null, { status: 503 }) : HttpResponse.json(herbert),
      ),
    );
    await renderAt(`/author/${HERBERT_ID}`);
    expect(await screen.findByText("Couldn’t load this author")).toBeOnTheScreen();

    fail = false;
    await fireEvent.press(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("header", { name: "Frank Herbert" })).toBeOnTheScreen();
  });

  it("speaks German", async () => {
    await act(async () => {
      await i18n.changeLanguage("de");
    });
    serveHerbert();
    await renderAt(`/author/${HERBERT_ID}`);

    expect(await screen.findByText("8 October 1920 – 11 February 1986")).toBeOnTheScreen();
    expect(screen.getByRole("header", { name: "Bücher" })).toBeOnTheScreen();
  });
});
