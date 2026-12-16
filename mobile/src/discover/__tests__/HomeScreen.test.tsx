import { act, fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { setItemAsync } from "../../../test/secureStore";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const RECOMMENDATIONS = `${API}/me/recommendations`;
const GENRE_BOOKS = `${API}/genres/:genre/books`;
const tokens = { accessToken: "access-1", refreshToken: "refresh-1", tokenType: "Bearer", expiresIn: 900 };

function page(titles: string[], number = 0, totalPages = 1) {
  return {
    content: titles.map((title) => ({
      id: `id-${title}`,
      title,
      authors: [{ id: "a1", name: "Ursula K. Le Guin" }],
      averageRating: 4.5,
      reviewCount: 12,
    })),
    page: { size: 20, number, totalElements: titles.length, totalPages },
  };
}

async function signedIn() {
  await setItemAsync("dogear.session", JSON.stringify(tokens));
  server.use(http.get(`${API}/me/reading`, () => HttpResponse.json([])));
}

describe("Home for a signed-in reader", () => {
  beforeEach(signedIn);

  it("lists recommendations with their ratings", async () => {
    server.use(
      http.get(RECOMMENDATIONS, ({ request }) =>
        request.headers.get("Authorization") === "Bearer access-1"
          ? HttpResponse.json(page(["The Dispossessed"]))
          : HttpResponse.json({}, { status: 401 }),
      ),
    );
    await renderAt("/home");

    expect(
      await screen.findByRole("link", { name: "The Dispossessed, Ursula K. Le Guin, Rated 4.5 from 12 reviews" }),
    ).toBeOnTheScreen();
    expect(screen.getByRole("header", { name: "Home" })).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Log in" })).not.toBeOnTheScreen();
  });

  it("loads the next page at the end of the list", async () => {
    server.use(
      http.get(RECOMMENDATIONS, ({ request }) => {
        const number = Number(new URL(request.url).searchParams.get("page"));
        return HttpResponse.json(page([number === 0 ? "The Dispossessed" : "Tehanu"], number, 2));
      }),
    );
    await renderAt("/home");
    await screen.findByRole("link", { name: /^The Dispossessed/ });

    await fireEvent(screen.getByTestId("book-list"), "onEndReached");

    expect(await screen.findByRole("link", { name: /^Tehanu/ })).toBeOnTheScreen();
  });

  it("narrows the recommendations to a genre and back to all genres", async () => {
    const asked: (string | null)[] = [];
    server.use(
      http.get(RECOMMENDATIONS, ({ request }) => {
        const genre = new URL(request.url).searchParams.get("genre");
        asked.push(genre);
        return HttpResponse.json(page([genre === "HORROR" ? "Finding My Elegy" : "The Dispossessed"]));
      }),
    );
    await renderAt("/home");
    await screen.findByRole("link", { name: /^The Dispossessed/ });

    await fireEvent.press(screen.getByRole("button", { name: "Genre" }));
    await fireEvent.press(await screen.findByRole("radio", { name: "Horror" }));

    expect(await screen.findByRole("link", { name: /^Finding My Elegy/ })).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Genre: Horror" })).toBeOnTheScreen();

    await fireEvent.press(screen.getByRole("button", { name: "Genre: Horror" }));
    await fireEvent.press(await screen.findByRole("radio", { name: "Any genre" }));

    expect(await screen.findByRole("link", { name: /^The Dispossessed/ })).toBeOnTheScreen();
    expect(asked.slice(0, 2)).toEqual([null, "HORROR"]);
  });

  it("says when a genre has no recommendations and offers all genres again", async () => {
    server.use(
      http.get(RECOMMENDATIONS, ({ request }) =>
        HttpResponse.json(page(new URL(request.url).searchParams.has("genre") ? [] : ["The Dispossessed"])),
      ),
    );
    await renderAt("/home");
    await screen.findByRole("link", { name: /^The Dispossessed/ });
    await fireEvent.press(screen.getByRole("button", { name: "Genre" }));
    await fireEvent.press(await screen.findByRole("radio", { name: "Thriller" }));

    expect(await screen.findByText("No recommendations in this genre")).toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("button", { name: "Show all genres" }));

    expect(await screen.findByRole("link", { name: /^The Dispossessed/ })).toBeOnTheScreen();
  });

  it("says when there are no recommendations yet and offers search", async () => {
    server.use(http.get(RECOMMENDATIONS, () => HttpResponse.json(page([]))));
    await renderAt("/home");

    expect(await screen.findByText("No recommendations yet")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Search books" })).toBeOnTheScreen();
  });

  it("shows an error with a retry that recovers", async () => {
    let fail = true;
    server.use(
      http.get(RECOMMENDATIONS, () =>
        fail ? new HttpResponse(null, { status: 503 }) : HttpResponse.json(page(["Tehanu"])),
      ),
    );
    await renderAt("/home");
    expect(await screen.findByText("Couldn’t load recommendations")).toBeOnTheScreen();

    fail = false;
    await fireEvent.press(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("link", { name: /^Tehanu/ })).toBeOnTheScreen();
  });

  it("speaks German", async () => {
    await act(async () => {
      await i18n.changeLanguage("de");
    });
    server.use(http.get(RECOMMENDATIONS, () => HttpResponse.json(page([]))));
    await renderAt("/home");

    expect(screen.getByRole("header", { name: "Start" })).toBeOnTheScreen();
    expect(await screen.findByText("Noch keine Empfehlungen")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Bücher suchen" })).toBeOnTheScreen();
  });
});

describe("Home for a guest", () => {
  it("shows the books of a genre, lets the guest change it, and invites them to log in", async () => {
    const asked: string[] = [];
    server.use(
      http.get(GENRE_BOOKS, ({ params }) => {
        asked.push(String(params.genre));
        return HttpResponse.json(page([params.genre === "FANTASY" ? "A Wizard of Earthsea" : "The Lathe of Heaven"]));
      }),
    );
    await renderAt("/home");

    expect(await screen.findByRole("link", { name: /^A Wizard of Earthsea/ })).toBeOnTheScreen();
    expect(screen.getByText("Log in to get recommendations based on the books you read and rate.")).toBeOnTheScreen();

    await fireEvent.press(screen.getByRole("button", { name: "Genre: Fantasy" }));
    expect(screen.queryByRole("radio", { name: "Any genre" })).not.toBeOnTheScreen();
    await fireEvent.press(await screen.findByRole("radio", { name: "Science fiction" }));

    expect(await screen.findByRole("link", { name: /^The Lathe of Heaven/ })).toBeOnTheScreen();
    expect(asked).toEqual(["FANTASY", "SCIENCE_FICTION"]);

    await fireEvent.press(screen.getByRole("button", { name: "Log in" }));

    expect(await screen.findByLabelText("Email")).toBeOnTheScreen();
  });

  it("speaks German", async () => {
    await act(async () => {
      await i18n.changeLanguage("de");
    });
    server.use(http.get(GENRE_BOOKS, () => HttpResponse.json(page(["Erdsee"]))));
    await renderAt("/home");

    expect(await screen.findByRole("link", { name: /^Erdsee/ })).toBeOnTheScreen();
    expect(
      screen.getByText("Melde dich an, dann bekommst du Empfehlungen passend zu den Büchern, die du liest und bewertest."),
    ).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Genre: Fantasy" })).toBeOnTheScreen();
  });
});
