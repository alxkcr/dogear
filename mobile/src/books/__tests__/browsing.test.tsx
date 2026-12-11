import { fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import { renderAt } from "../../../test/render";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const DUNE_ID = "6f1c2a4e-0000-4000-8000-000000000001";
const HERBERT_ID = "6f1c2a4e-0000-4000-8000-0000000000a1";
const empty = { content: [], page: { size: 20, number: 0, totalElements: 0, totalPages: 0 } };

const dune = {
  id: DUNE_ID,
  title: "Dune",
  authors: [{ id: HERBERT_ID, name: "Frank Herbert" }],
  genres: ["SCIENCE_FICTION"],
  reviewCount: 0,
};

beforeEach(() => {
  server.use(
    http.get(`${API}/books/search`, () =>
      HttpResponse.json({
        content: [
          { id: DUNE_ID, title: "Dune", authors: [{ name: "Frank Herbert" }], source: "dogear" },
          {
            openLibraryKey: "/works/OL893416W",
            title: "Dune Messiah",
            authors: [{ name: "Frank Herbert" }],
            source: "openlibrary",
          },
        ],
        page: { size: 20, number: 0, totalElements: 2, totalPages: 1 },
      }),
    ),
    http.get(`${API}/books/${DUNE_ID}`, () => HttpResponse.json(dune)),
    http.get(`${API}/books/:id/editions`, () => HttpResponse.json(empty)),
    http.get(`${API}/books/open-library/works/OL893416W`, () =>
      HttpResponse.json({ ...dune, id: "6f1c2a4e-0000-4000-8000-000000000002", title: "Dune Messiah" }),
    ),
    http.get(`${API}/authors/${HERBERT_ID}`, () => HttpResponse.json({ id: HERBERT_ID, name: "Frank Herbert" })),
    http.get(`${API}/authors/${HERBERT_ID}/books`, () => HttpResponse.json(empty)),
    http.get(`${API}/genres/SCIENCE_FICTION/books`, () => HttpResponse.json(empty)),
  );
});

async function search(text: string) {
  await fireEvent.changeText(screen.getByLabelText("Search books"), text);
}

describe("browsing from a search result", () => {
  it("opens the book, then its author", async () => {
    await renderAt("/search");
    await search("dune");

    await fireEvent.press(await screen.findByRole("link", { name: "Dune, Frank Herbert" }));
    expect(await screen.findByRole("header", { name: "Dune" })).toBeOnTheScreen();

    await fireEvent.press(screen.getByRole("link", { name: "Frank Herbert" }));
    expect(await screen.findByRole("header", { name: "Frank Herbert" })).toBeOnTheScreen();
  });

  it("opens a genre from the book", async () => {
    await renderAt("/search");
    await search("dune");
    await fireEvent.press(await screen.findByRole("link", { name: "Dune, Frank Herbert" }));

    await fireEvent.press(await screen.findByRole("link", { name: "Science fiction" }));

    expect(await screen.findByRole("header", { name: "Science fiction" })).toBeOnTheScreen();
  });

  it("imports an Open Library result when it is opened", async () => {
    await renderAt("/search");
    await search("dune");

    await fireEvent.press(await screen.findByRole("link", { name: "Dune Messiah, Frank Herbert, From Open Library" }));

    expect(await screen.findByRole("header", { name: "Dune Messiah" })).toBeOnTheScreen();
  });
});
