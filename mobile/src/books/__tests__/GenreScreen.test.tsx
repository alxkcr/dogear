import { act, fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { server } from "../../../test/server";

const GENRE_BOOKS = "http://api.test/api/v1/genres/:genre/books";

function page(titles: string[], number = 0, totalPages = 1, totalElements = titles.length) {
  return {
    content: titles.map((title) => ({ id: `id-${title}`, title, authors: [{ id: "a1", name: "Ursula K. Le Guin" }] })),
    page: { size: 20, number, totalElements, totalPages },
  };
}

describe("GenreScreen", () => {
  it("lists the books in a genre", async () => {
    const asked: string[] = [];
    server.use(
      http.get(GENRE_BOOKS, ({ params }) => {
        asked.push(String(params.genre));
        return HttpResponse.json(page(["A Wizard of Earthsea", "The Left Hand of Darkness"], 0, 1, 2));
      }),
    );
    await renderAt("/genre/FANTASY");

    expect(screen.getByRole("header", { name: "Fantasy" })).toBeOnTheScreen();
    expect(await screen.findByRole("link", { name: "A Wizard of Earthsea, Ursula K. Le Guin" })).toBeOnTheScreen();
    expect(screen.getByText("2 books")).toBeOnTheScreen();
    expect(asked).toEqual(["FANTASY"]);
  });

  it("loads the next page at the end of the list", async () => {
    server.use(
      http.get(GENRE_BOOKS, ({ request }) => {
        const number = Number(new URL(request.url).searchParams.get("page"));
        return HttpResponse.json(page([number === 0 ? "A Wizard of Earthsea" : "Tehanu"], number, 2, 2));
      }),
    );
    await renderAt("/genre/FANTASY");
    await screen.findByRole("link", { name: "A Wizard of Earthsea, Ursula K. Le Guin" });

    await fireEvent(screen.getByTestId("book-list"), "onEndReached");

    expect(await screen.findByRole("link", { name: "Tehanu, Ursula K. Le Guin" })).toBeOnTheScreen();
  });

  it("says when a genre has no books yet and offers search", async () => {
    server.use(http.get(GENRE_BOOKS, () => HttpResponse.json(page([]))));
    await renderAt("/genre/POETRY");

    expect(await screen.findByText("No books in this genre yet")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Search books" })).toBeOnTheScreen();
  });

  it("says when a genre doesn't exist", async () => {
    await renderAt("/genre/WESTERN");

    expect(screen.getByText("This genre doesn’t exist")).toBeOnTheScreen();
  });

  it("shows an error with a retry that recovers", async () => {
    let fail = true;
    server.use(
      http.get(GENRE_BOOKS, () =>
        fail ? new HttpResponse(null, { status: 503 }) : HttpResponse.json(page(["Tehanu"])),
      ),
    );
    await renderAt("/genre/FANTASY");
    expect(await screen.findByText("Couldn’t load these books")).toBeOnTheScreen();

    fail = false;
    await fireEvent.press(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("link", { name: "Tehanu, Ursula K. Le Guin" })).toBeOnTheScreen();
  });

  it("speaks German", async () => {
    await act(async () => {
      await i18n.changeLanguage("de");
    });
    server.use(http.get(GENRE_BOOKS, () => HttpResponse.json(page(["Tehanu"]))));
    await renderAt("/genre/SCIENCE_FICTION");

    expect(screen.getByRole("header", { name: "Science-Fiction" })).toBeOnTheScreen();
    expect(await screen.findByText("1 Buch")).toBeOnTheScreen();
  });
});
