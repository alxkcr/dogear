import { act, fireEvent, screen, waitFor } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import i18n from "../../i18n";
import { renderWithClient } from "../../../test/render";
import { server } from "../../../test/server";
import { SearchScreen } from "../SearchScreen";
import { TYPING_PAUSE_MS } from "../useBookSearch";

const SEARCH_URL = "http://api.test/api/v1/books/search";

type Book = { title: string; author: string; source?: "dogear" | "openlibrary" };

const CATALOG: Book[] = [
  { title: "Dune", author: "Frank Herbert" },
  { title: "Dune Messiah", author: "Frank Herbert", source: "openlibrary" },
  { title: "Emma", author: "Jane Austen" },
];

function page(books: Book[]) {
  return {
    content: books.map((book, index) => ({
      id: book.source === "openlibrary" ? undefined : `id-${book.title}`,
      openLibraryKey: book.source === "openlibrary" ? `/works/OL${index}W` : undefined,
      title: book.title,
      authors: [{ name: book.author }],
      source: book.source ?? "dogear",
    })),
    page: { size: 20, number: 0, totalElements: books.length, totalPages: 1 },
  };
}

function matching(q: string | null) {
  return CATALOG.filter((book) => book.title.toLowerCase().startsWith((q ?? "").toLowerCase()));
}

type Gate = { open: () => void; opened: Promise<void> };

function gate(): Gate {
  let open = () => {};
  const opened = new Promise<void>((resolve) => {
    open = resolve;
  });
  return { open, opened };
}

function recordSearches(gates: Record<string, Gate> = {}) {
  const requests: URLSearchParams[] = [];
  server.use(
    http.get(SEARCH_URL, async ({ request }) => {
      const params = new URL(request.url).searchParams;
      requests.push(params);
      await gates[params.get("q") ?? ""]?.opened;
      return HttpResponse.json(page(matching(params.get("q"))));
    }),
  );
  return requests;
}

async function type(text: string, field = "Search books") {
  await fireEvent.changeText(screen.getByLabelText(field), text);
}

async function chooseGenre(genre: string) {
  await fireEvent.press(screen.getByRole("button", { name: "Genre" }));
  await fireEvent.press(screen.getByRole("radio", { name: genre }));
}

describe("SearchScreen", () => {
  it("invites a guest to search before anything is typed", async () => {
    await renderWithClient(<SearchScreen />);

    expect(screen.getByText("Find a book")).toBeOnTheScreen();
  });

  it("shows matching books after a typing pause and marks Open Library results", async () => {
    recordSearches();
    await renderWithClient(<SearchScreen />);

    await type("dune");

    expect(await screen.findByLabelText("Dune, Frank Herbert")).toBeOnTheScreen();
    expect(screen.getByLabelText("Dune Messiah, Frank Herbert, From Open Library")).toBeOnTheScreen();
    expect(screen.getByText("From Open Library")).toBeOnTheScreen();
  });

  it("sends one request for a burst of keystrokes", async () => {
    const requests = recordSearches();
    await renderWithClient(<SearchScreen />);

    await type("d");
    await type("du");
    await type("dun");
    await type("dune");

    expect(await screen.findByLabelText("Dune, Frank Herbert")).toBeOnTheScreen();
    expect(requests.map((params) => params.get("q"))).toEqual(["dune"]);
  });

  it("keeps the previous results visible while the next ones load", async () => {
    const emma = gate();
    const requests = recordSearches({ emma });
    await renderWithClient(<SearchScreen />);
    await type("dune");
    await screen.findByLabelText("Dune, Frank Herbert");

    await type("emma");
    await waitFor(() => expect(requests).toHaveLength(2));

    expect(screen.getByLabelText("Dune, Frank Herbert")).toBeOnTheScreen();
    expect(screen.queryByRole("progressbar", { name: "Searching books" })).not.toBeOnTheScreen();

    await act(async () => emma.open());
    expect(await screen.findByLabelText("Emma, Jane Austen")).toBeOnTheScreen();
    expect(screen.queryByLabelText("Dune, Frank Herbert")).not.toBeOnTheScreen();
  });

  it("never lets a late answer to an older query replace newer results", async () => {
    const dune = gate();
    const requests = recordSearches({ dune });
    await renderWithClient(<SearchScreen />);

    await type("dune");
    await waitFor(() => expect(requests).toHaveLength(1));
    await type("emma");
    expect(await screen.findByLabelText("Emma, Jane Austen")).toBeOnTheScreen();

    await act(async () => {
      dune.open();
      await new Promise((resolve) => setTimeout(resolve, TYPING_PAUSE_MS));
    });

    expect(screen.getByLabelText("Emma, Jane Austen")).toBeOnTheScreen();
    expect(screen.queryByLabelText("Dune, Frank Herbert")).not.toBeOnTheScreen();
  });

  it("applies a filter change without waiting for a typing pause", async () => {
    const requests = recordSearches();
    await renderWithClient(<SearchScreen />);

    const chosenAt = Date.now();
    await chooseGenre("Fantasy");
    await waitFor(() => expect(requests).toHaveLength(1));

    expect(Date.now() - chosenAt).toBeLessThan(TYPING_PAUSE_MS);
    expect(requests[0]?.get("genre")).toBe("FANTASY");
    expect(screen.getByRole("button", { name: "Genre: Fantasy" })).toBeOnTheScreen();
    expect(await screen.findByLabelText("Dune, Frank Herbert")).toBeOnTheScreen();
  });

  it("shows a loading placeholder when the first answer is slow", async () => {
    const dune = gate();
    recordSearches({ dune });
    await renderWithClient(<SearchScreen />);

    await type("dune");

    expect(
      await screen.findByRole("progressbar", { name: "Searching books" }, { timeout: 2000 }),
    ).toBeOnTheScreen();
    await act(async () => dune.open());
    expect(await screen.findByLabelText("Dune, Frank Herbert")).toBeOnTheScreen();
  });

  it("says so when nothing matches", async () => {
    recordSearches();
    await renderWithClient(<SearchScreen />);

    await type("zzz");

    expect(await screen.findByText("No books match “zzz”")).toBeOnTheScreen();
  });

  it("offers to clear filters when nothing matches them", async () => {
    const requests = recordSearches();
    await renderWithClient(<SearchScreen />);
    await type("zzz");
    await screen.findByText("No books match “zzz”");
    await chooseGenre("Fantasy");
    await waitFor(() => expect(requests).toHaveLength(2));

    await fireEvent.press(await screen.findByRole("button", { name: "Clear filters" }));

    expect(screen.getByRole("button", { name: "Genre" })).toBeOnTheScreen();
    expect(await screen.findByText("Check the spelling or search for the author’s name.")).toBeOnTheScreen();
  });

  it("shows an error with a retry that recovers", async () => {
    let fail = true;
    server.use(
      http.get(SEARCH_URL, () =>
        fail ? new HttpResponse(null, { status: 503 }) : HttpResponse.json(page(matching("dune"))),
      ),
    );
    await renderWithClient(<SearchScreen />);
    await type("dune");
    expect(await screen.findByText("Couldn’t search books")).toBeOnTheScreen();

    fail = false;
    await fireEvent.press(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByLabelText("Dune, Frank Herbert")).toBeOnTheScreen();
  });

  it("returns to the invitation when the search is cleared", async () => {
    recordSearches();
    await renderWithClient(<SearchScreen />);
    await type("dune");
    await screen.findByLabelText("Dune, Frank Herbert");

    await fireEvent.press(screen.getByRole("button", { name: "Clear search" }));

    expect(screen.getByText("Find a book")).toBeOnTheScreen();
  });

  it("speaks German", async () => {
    await act(async () => {
      await i18n.changeLanguage("de");
    });
    recordSearches();
    await renderWithClient(<SearchScreen />);

    await type("zzz", "Bücher suchen");

    expect(await screen.findByText("Keine Bücher zu „zzz“")).toBeOnTheScreen();
  });
});
