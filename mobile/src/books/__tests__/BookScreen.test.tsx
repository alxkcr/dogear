import { act, fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const DUNE_ID = "6f1c2a4e-0000-4000-8000-000000000001";
const HERBERT_ID = "6f1c2a4e-0000-4000-8000-0000000000a1";

const dune = {
  id: DUNE_ID,
  openLibraryKey: "/works/OL893415W",
  title: "Dune",
  authors: [{ id: HERBERT_ID, name: "Frank Herbert" }],
  description: "Set on the desert planet Arrakis, Dune is the story of the boy Paul Atreides.",
  firstPublishYear: 1965,
  genres: ["SCIENCE_FICTION", "CLASSICS"],
  subjects: ["Desert", "Ecology"],
  cover: { medium: "https://covers.test/dune-M.jpg", large: "https://covers.test/dune-L.jpg" },
  averageRating: 4.25,
  reviewCount: 12,
};

const editions = {
  content: [
    {
      id: "e1",
      isbn13: "9780441172719",
      publisher: "Ace Books",
      language: "eng",
      publishDate: "1990",
      pageCount: 535,
    },
  ],
  page: { size: 20, number: 0, totalElements: 1, totalPages: 1 },
};

function serveDune() {
  server.use(
    http.get(`${API}/books/${DUNE_ID}`, () => HttpResponse.json(dune)),
    http.get(`${API}/books/${DUNE_ID}/editions`, () => HttpResponse.json(editions)),
  );
}

describe("BookScreen", () => {
  it("shows the book with its authors, genres, subjects, rating and editions", async () => {
    serveDune();
    await renderAt(`/books/${DUNE_ID}`);

    expect(await screen.findByRole("header", { name: "Dune" })).toBeOnTheScreen();
    expect(screen.getByRole("link", { name: "Frank Herbert" })).toBeOnTheScreen();
    expect(screen.getByText("First published 1965")).toBeOnTheScreen();
    expect(screen.getByText(/the boy Paul Atreides/)).toBeOnTheScreen();
    expect(screen.getByLabelText("Rated 4.3 from 12 reviews")).toBeOnTheScreen();
    expect(screen.getByRole("link", { name: "Science fiction" })).toBeOnTheScreen();
    expect(screen.getByRole("link", { name: "Classics" })).toBeOnTheScreen();
    expect(screen.getByText("Desert · Ecology")).toBeOnTheScreen();
    expect(await screen.findByText("Ace Books, 1990")).toBeOnTheScreen();
  });

  it("imports an Open Library result and shows the Dogear book", async () => {
    const imported: string[] = [];
    serveDune();
    server.use(
      http.get(`${API}/books/open-library/works/:workId`, ({ params }) => {
        imported.push(String(params.workId));
        return HttpResponse.json(dune);
      }),
    );
    await renderAt("/books/OL893415W");

    expect(await screen.findByRole("header", { name: "Dune" })).toBeOnTheScreen();
    expect(imported).toEqual(["OL893415W"]);
    expect(await screen.findByText("Ace Books, 1990")).toBeOnTheScreen();
  });

  it("says when a book doesn't exist and offers search", async () => {
    server.use(http.get(`${API}/books/:id`, () => new HttpResponse(null, { status: 404 })));
    await renderAt(`/books/${DUNE_ID}`);

    expect(await screen.findByText("Couldn’t find this book")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Search books" })).toBeOnTheScreen();
  });

  it("shows an error with a retry that recovers", async () => {
    let fail = true;
    serveDune();
    server.use(
      http.get(`${API}/books/${DUNE_ID}`, () =>
        fail ? new HttpResponse(null, { status: 503 }) : HttpResponse.json(dune),
      ),
    );
    await renderAt(`/books/${DUNE_ID}`);
    expect(await screen.findByText("Couldn’t load this book")).toBeOnTheScreen();

    fail = false;
    await fireEvent.press(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("header", { name: "Dune" })).toBeOnTheScreen();
  });

  it("says when a book has no reviews", async () => {
    server.use(
      http.get(`${API}/books/${DUNE_ID}`, () => HttpResponse.json({ ...dune, averageRating: undefined, reviewCount: 0 })),
      http.get(`${API}/books/${DUNE_ID}/editions`, () => HttpResponse.json(editions)),
    );
    await renderAt(`/books/${DUNE_ID}`);

    expect(await screen.findByText("No reviews yet")).toBeOnTheScreen();
  });

  it("says when the editions are slow to load", async () => {
    let open = () => {};
    const gate = new Promise<void>((resolve) => {
      open = resolve;
    });
    server.use(
      http.get(`${API}/books/${DUNE_ID}`, () => HttpResponse.json(dune)),
      http.get(`${API}/books/${DUNE_ID}/editions`, async () => {
        await gate;
        return HttpResponse.json(editions);
      }),
    );
    await renderAt(`/books/${DUNE_ID}`);
    await screen.findByRole("header", { name: "Dune" });
    expect(screen.queryByLabelText("Loading editions")).not.toBeOnTheScreen();

    expect(await screen.findByLabelText("Loading editions", {}, { timeout: 2000 })).toBeOnTheScreen();
    await act(async () => open());
    expect(await screen.findByText("Ace Books, 1990")).toBeOnTheScreen();
  });

  it("names an author without a page as plain text", async () => {
    server.use(
      http.get(`${API}/books/${DUNE_ID}`, () =>
        HttpResponse.json({ ...dune, authors: [{ id: HERBERT_ID, name: "Frank Herbert" }, { name: "Brian Herbert" }] }),
      ),
      http.get(`${API}/books/${DUNE_ID}/editions`, () => HttpResponse.json(editions)),
    );
    await renderAt(`/books/${DUNE_ID}`);

    expect(await screen.findByRole("link", { name: "Frank Herbert" })).toBeOnTheScreen();
    expect(screen.getByText("Brian Herbert")).toBeOnTheScreen();
    expect(screen.queryByRole("link", { name: "Brian Herbert" })).not.toBeOnTheScreen();
  });

  it("shows the large cover and falls back to the placeholder when it fails to load", async () => {
    serveDune();
    await renderAt(`/books/${DUNE_ID}`);
    await screen.findByRole("header", { name: "Dune" });

    const image = screen.getByTestId("cover-image", { includeHiddenElements: true });
    expect(image.props.source).toEqual({ uri: "https://covers.test/dune-L.jpg" });

    await fireEvent(image, "error");

    expect(screen.queryByTestId("cover-image", { includeHiddenElements: true })).toBeNull();
    expect(screen.getAllByText("Dune", { includeHiddenElements: true })).toHaveLength(2);
  });

  it("shows a placeholder cover for a book without one", async () => {
    server.use(
      http.get(`${API}/books/${DUNE_ID}`, () => HttpResponse.json({ ...dune, cover: undefined })),
      http.get(`${API}/books/${DUNE_ID}/editions`, () => HttpResponse.json(editions)),
    );
    await renderAt(`/books/${DUNE_ID}`);
    await screen.findByRole("header", { name: "Dune" });

    expect(screen.queryByTestId("cover-image", { includeHiddenElements: true })).toBeNull();
    expect(screen.getAllByText("Dune", { includeHiddenElements: true })).toHaveLength(2);
  });

  it("loads more editions on request", async () => {
    server.use(
      http.get(`${API}/books/${DUNE_ID}`, () => HttpResponse.json(dune)),
      http.get(`${API}/books/${DUNE_ID}/editions`, ({ request }) => {
        const page = Number(new URL(request.url).searchParams.get("page"));
        const publisher = page === 0 ? "Ace Books" : "Hodder";
        return HttpResponse.json({
          content: [{ id: `e${page}`, publisher, publishDate: "1990" }],
          page: { size: 1, number: page, totalElements: 2, totalPages: 2 },
        });
      }),
    );
    await renderAt(`/books/${DUNE_ID}`);
    await screen.findByText("Ace Books, 1990");

    await fireEvent.press(screen.getByRole("button", { name: "Show more editions" }));

    expect(await screen.findByText("Hodder, 1990")).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Show more editions" })).not.toBeOnTheScreen();
  });

  it("speaks German", async () => {
    await act(async () => {
      await i18n.changeLanguage("de");
    });
    serveDune();
    await renderAt(`/books/${DUNE_ID}`);

    expect(await screen.findByText("Erstmals erschienen 1965")).toBeOnTheScreen();
    expect(screen.getByLabelText("Bewertet mit 4,3 aus 12 Rezensionen")).toBeOnTheScreen();
    expect(screen.getByRole("link", { name: "Science-Fiction" })).toBeOnTheScreen();
    expect(await screen.findByText("Englisch · 535 Seiten · ISBN 9780441172719")).toBeOnTheScreen();
  });
});
