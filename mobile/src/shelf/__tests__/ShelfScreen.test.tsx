import { act, fireEvent, screen } from "@testing-library/react-native";
import { router } from "expo-router";
import { http, HttpResponse } from "msw";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { setItemAsync } from "../../../test/secureStore";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const tokens = { accessToken: "access-1", refreshToken: "refresh-1" };

type Status = "WANT_TO_READ" | "READING" | "READ" | "DID_NOT_FINISH";
type Entry = { status: Status; book: { id: string; title: string; authors: { name: string }[] } };

const book = (n: number, title: string, author: string) => ({
  id: `6f1c2a4e-0000-4000-8000-00000000000${n}`,
  title,
  authors: [{ name: author }],
});

const dune = book(1, "Dune", "Frank Herbert");
const emma = book(2, "Emma", "Jane Austen");
const momo = book(3, "Momo", "Michael Ende");
const ulysses = book(4, "Ulysses", "James Joyce");

const aceEdition = { id: "e1000000-0000-4000-8000-000000000001", publisher: "Ace Books", publishDate: "1990", pageCount: 535 };
const duneEditions = [aceEdition, { id: "e1000000-0000-4000-8000-000000000002", publisher: "Chilton", publishDate: "1965" }];

function paged<T>(content: T[], total = content.length, number = 0, size = 20) {
  return { content, page: { size, number, totalElements: total, totalPages: Math.ceil(total / size) } };
}

function serveShelf(initial: Entry[]) {
  const shelf = { entries: initial.map((entry) => ({ ...entry })), moves: [] as unknown[], removed: [] as string[], down: false, pageSize: 20 };
  server.use(
    http.get(`${API}/me/shelf`, ({ request }) => {
      if (request.headers.get("Authorization") !== "Bearer access-1") {
        return HttpResponse.json({}, { status: 401 });
      }
      if (shelf.down) {
        return new HttpResponse(null, { status: 503 });
      }
      const url = new URL(request.url);
      const page = Number(url.searchParams.get("page") ?? 0);
      const size = shelf.pageSize;
      const matching = shelf.entries.filter((entry) => entry.status === url.searchParams.get("status"));
      return HttpResponse.json(paged(matching.slice(page * size, (page + 1) * size), matching.length, page, size));
    }),
    http.patch(`${API}/me/shelf/:bookId`, async ({ request, params }) => {
      const body = (await request.json()) as { status: Status };
      shelf.moves.push({ bookId: params.bookId, ...body });
      if (shelf.down) {
        return new HttpResponse(null, { status: 503 });
      }
      const entry = shelf.entries.find((candidate) => candidate.book.id === params.bookId);
      if (!entry) {
        return HttpResponse.json({}, { status: 404 });
      }
      entry.status = body.status;
      return HttpResponse.json(entry);
    }),
    http.delete(`${API}/me/shelf/:bookId`, ({ params }) => {
      shelf.removed.push(String(params.bookId));
      shelf.entries = shelf.entries.filter((entry) => entry.book.id !== params.bookId);
      return new HttpResponse(null, { status: 204 });
    }),
    http.get(`${API}/books/:bookId/editions`, ({ params }) =>
      HttpResponse.json(paged(params.bookId === dune.id ? duneEditions : [])),
    ),
  );
  return shelf;
}

async function openShelf() {
  await setItemAsync("dogear.session", JSON.stringify(tokens));
  await renderAt("/shelf");
}

async function openActions(title: string) {
  await fireEvent.press(await screen.findByRole("button", { name: `Shelf actions for ${title}` }));
}

describe("ShelfScreen", () => {
  it("lists the reader's books by shelf status", async () => {
    serveShelf([
      { status: "WANT_TO_READ", book: dune },
      { status: "WANT_TO_READ", book: emma },
      { status: "READING", book: momo },
      { status: "DID_NOT_FINISH", book: ulysses },
    ]);
    await openShelf();

    expect(await screen.findByRole("link", { name: "Dune, Frank Herbert" })).toBeOnTheScreen();
    expect(screen.getByRole("link", { name: "Emma, Jane Austen" })).toBeOnTheScreen();
    expect(screen.queryByRole("link", { name: "Momo, Michael Ende" })).not.toBeOnTheScreen();
    expect(screen.getByRole("tab", { name: "Want to read, 2 books", selected: true })).toBeOnTheScreen();
    expect(screen.getByRole("tab", { name: "Read, 0 books", selected: false })).toBeOnTheScreen();

    await fireEvent.press(await screen.findByRole("tab", { name: "Reading, 1 book" }));

    expect(await screen.findByRole("link", { name: "Momo, Michael Ende" })).toBeOnTheScreen();
    expect(screen.queryByRole("link", { name: "Dune, Frank Herbert" })).not.toBeOnTheScreen();

    await fireEvent.press(screen.getByRole("tab", { name: "Didn’t finish, 1 book" }));

    expect(await screen.findByRole("link", { name: "Ulysses, James Joyce" })).toBeOnTheScreen();
  });

  it("starts a reading session with the page count of the chosen edition", async () => {
    const shelf = serveShelf([{ status: "WANT_TO_READ", book: dune }]);
    await openShelf();

    await openActions("Dune");
    expect(screen.getByText("On your shelf: Want to read")).toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("button", { name: "Start reading" }));
    await fireEvent.press(await screen.findByRole("radio", { name: "Ace Books, 1990, 535 pages" }));
    expect(screen.getByLabelText("Pages")).toHaveDisplayValue("535");
    expect(screen.queryByRole("radio", { name: /Chilton/ })).not.toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("button", { name: "Start reading" }));

    expect(await screen.findByText("Moved “Dune” to “Reading”.")).toBeOnTheScreen();
    expect(shelf.moves).toEqual([{ bookId: dune.id, status: "READING", totalPages: 535, editionId: aceEdition.id }]);
    expect(screen.queryByRole("link", { name: "Dune, Frank Herbert" })).not.toBeOnTheScreen();
    expect(screen.getByRole("tab", { name: "Reading, 1 book" })).toBeOnTheScreen();
    expect(screen.getByText("Nothing you want to read yet")).toBeOnTheScreen();
  });

  it("drops the chosen edition and the error once the reader types their own page count", async () => {
    const shelf = serveShelf([{ status: "WANT_TO_READ", book: dune }]);
    await openShelf();

    await openActions("Dune");
    await fireEvent.press(screen.getByRole("button", { name: "Start reading" }));
    await fireEvent.press(screen.getByRole("button", { name: "Start reading" }));
    expect(screen.getByText("Enter the number of pages, for example 320.")).toBeOnTheScreen();
    await fireEvent.press(await screen.findByRole("radio", { name: "Ace Books, 1990, 535 pages" }));
    await fireEvent.changeText(screen.getByLabelText("Pages"), "612");

    expect(screen.queryByText("Enter the number of pages, for example 320.")).not.toBeOnTheScreen();
    expect(screen.getByRole("radio", { name: "Ace Books, 1990, 535 pages" })).not.toBeChecked();
    await fireEvent.press(screen.getByRole("button", { name: "Start reading" }));

    expect(await screen.findByText("Moved “Dune” to “Reading”.")).toBeOnTheScreen();
    expect(shelf.moves).toEqual([{ bookId: dune.id, status: "READING", totalPages: 612 }]);
  });

  it("starts a reading session with a typed page count, and asks for one when it is missing", async () => {
    const shelf = serveShelf([{ status: "WANT_TO_READ", book: emma }]);
    await openShelf();

    await openActions("Emma");
    await fireEvent.press(screen.getByRole("button", { name: "Start reading" }));
    await fireEvent.press(screen.getByRole("button", { name: "Start reading" }));

    expect(await screen.findByText("Enter the number of pages, for example 320.")).toBeOnTheScreen();
    expect(shelf.moves).toEqual([]);

    await fireEvent.changeText(screen.getByLabelText("Pages"), "474");
    await fireEvent.press(screen.getByRole("button", { name: "Start reading" }));

    expect(await screen.findByText("Moved “Emma” to “Reading”.")).toBeOnTheScreen();
    expect(shelf.moves).toEqual([{ bookId: emma.id, status: "READING", totalPages: 474 }]);
  });

  it("finishes one reading session and abandons another", async () => {
    const shelf = serveShelf([
      { status: "READING", book: momo },
      { status: "READING", book: ulysses },
    ]);
    await openShelf();
    await fireEvent.press(await screen.findByRole("tab", { name: "Reading, 2 books" }));

    await openActions("Momo");
    await fireEvent.press(screen.getByRole("button", { name: "Finish book" }));
    expect(await screen.findByText("Moved “Momo” to “Read”.")).toBeOnTheScreen();

    await openActions("Ulysses");
    expect(screen.queryByText("Moved “Momo” to “Read”.")).not.toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("button", { name: "Stop reading" }));
    expect(await screen.findByText("Moved “Ulysses” to “Didn’t finish”.")).toBeOnTheScreen();

    expect(shelf.moves).toEqual([
      { bookId: momo.id, status: "READ" },
      { bookId: ulysses.id, status: "DID_NOT_FINISH" },
    ]);
    expect(screen.getByRole("tab", { name: "Read, 1 book" })).toBeOnTheScreen();
    expect(screen.getByRole("tab", { name: "Didn’t finish, 1 book" })).toBeOnTheScreen();
    expect(screen.getByText("Nothing on the go")).toBeOnTheScreen();
  });

  it("starts a new session to read a finished book again", async () => {
    const shelf = serveShelf([{ status: "READ", book: momo }]);
    await openShelf();
    await fireEvent.press(await screen.findByRole("tab", { name: "Read, 1 book" }));

    await openActions("Momo");
    await fireEvent.press(screen.getByRole("button", { name: "Read again" }));
    await fireEvent.changeText(screen.getByLabelText("Pages"), "304");
    await fireEvent.press(screen.getByRole("button", { name: "Read again" }));

    expect(await screen.findByText("Moved “Momo” to “Reading”.")).toBeOnTheScreen();
    expect(shelf.moves).toEqual([{ bookId: momo.id, status: "READING", totalPages: 304 }]);
  });

  it("moves a book to another shelf status without a session", async () => {
    const shelf = serveShelf([{ status: "WANT_TO_READ", book: emma }]);
    await openShelf();

    await openActions("Emma");
    expect(screen.getByRole("button", { name: "Move to “Didn’t finish”" })).toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("button", { name: "Move to “Read”" }));

    expect(await screen.findByText("Moved “Emma” to “Read”.")).toBeOnTheScreen();
    expect(shelf.moves).toEqual([{ bookId: emma.id, status: "READ" }]);
  });

  it("removes a book after confirming, and keeps it when the reader backs out", async () => {
    const shelf = serveShelf([{ status: "WANT_TO_READ", book: emma }]);
    await openShelf();

    await openActions("Emma");
    await fireEvent.press(screen.getByRole("button", { name: "Remove from shelf" }));
    expect(screen.getByText("Remove “Emma” from your shelf?")).toBeOnTheScreen();
    expect(screen.getByText("Your reading history for this book is removed for good.")).toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("button", { name: "Keep on shelf" }));
    await fireEvent.press(screen.getByRole("button", { name: "Close" }));

    expect(shelf.removed).toEqual([]);
    expect(screen.getByRole("link", { name: "Emma, Jane Austen" })).toBeOnTheScreen();

    await openActions("Emma");
    await fireEvent.press(screen.getByRole("button", { name: "Remove from shelf" }));
    await fireEvent.press(screen.getByRole("button", { name: "Remove from shelf" }));

    expect(await screen.findByText("Removed “Emma” from your shelf.")).toBeOnTheScreen();
    expect(shelf.removed).toEqual([emma.id]);
    expect(screen.getByText("Your shelf is empty")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Search books" })).toBeOnTheScreen();
  });

  it("keeps the actions open and says so when a change fails", async () => {
    const shelf = serveShelf([{ status: "READING", book: momo }]);
    await openShelf();
    await fireEvent.press(await screen.findByRole("tab", { name: "Reading, 1 book" }));
    await openActions("Momo");
    shelf.down = true;

    await fireEvent.press(screen.getByRole("button", { name: "Finish book" }));

    expect(await screen.findByText("Couldn’t update your shelf. Try again.")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Finish book" })).toBeOnTheScreen();
  });

  it("loads more books of a status at the end of the list", async () => {
    const shelf = serveShelf([
      { status: "READ", book: emma },
      { status: "READ", book: momo },
      { status: "READ", book: ulysses },
    ]);
    shelf.pageSize = 2;
    await openShelf();
    await fireEvent.press(await screen.findByRole("tab", { name: "Read, 3 books" }));
    expect(await screen.findByRole("link", { name: "Momo, Michael Ende" })).toBeOnTheScreen();
    expect(screen.queryByRole("link", { name: "Ulysses, James Joyce" })).not.toBeOnTheScreen();

    await fireEvent(screen.getByTestId("shelf-list"), "onEndReached");

    expect(await screen.findByRole("link", { name: "Ulysses, James Joyce" })).toBeOnTheScreen();
  });

  it("shows an error with a retry that recovers", async () => {
    const shelf = serveShelf([{ status: "WANT_TO_READ", book: dune }]);
    shelf.down = true;
    await openShelf();

    expect(await screen.findByText("Couldn’t load your shelf")).toBeOnTheScreen();

    shelf.down = false;
    await fireEvent.press(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByRole("link", { name: "Dune, Frank Herbert" })).toBeOnTheScreen();
  });

  it("offers search when the shelf is empty", async () => {
    serveShelf([]);
    await openShelf();

    expect(await screen.findByText("Your shelf is empty")).toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("button", { name: "Search books" }));

    expect(await screen.findByLabelText("Search books")).toBeOnTheScreen();
  });

  it("lists a book the reader shelved from its page", async () => {
    const shelf = serveShelf([]);
    server.use(
      http.get(`${API}/books/${dune.id}`, () => HttpResponse.json({ ...dune, genres: [], subjects: [] })),
      http.get(`${API}/me/shelf/${dune.id}`, () => HttpResponse.json({}, { status: 404 })),
      http.post(`${API}/me/shelf`, () => {
        shelf.entries.push({ status: "WANT_TO_READ", book: dune });
        return HttpResponse.json({ status: "WANT_TO_READ", book: dune }, { status: 201 });
      }),
    );
    await openShelf();
    expect(await screen.findByText("Your shelf is empty")).toBeOnTheScreen();

    await act(async () => router.navigate(`/books/${dune.id}`));
    await fireEvent.press(await screen.findByRole("button", { name: "Want to read" }));
    expect(await screen.findByText("On your shelf: Want to read")).toBeOnTheScreen();
    await act(async () => router.back());

    expect(await screen.findByRole("link", { name: "Dune, Frank Herbert" })).toBeOnTheScreen();
    expect(screen.getByRole("tab", { name: "Want to read, 1 book" })).toBeOnTheScreen();
  });

  it("speaks German", async () => {
    await act(async () => {
      await i18n.changeLanguage("de");
    });
    serveShelf([{ status: "READING", book: momo }]);
    await openShelf();

    expect(await screen.findByRole("header", { name: "Regal" })).toBeOnTheScreen();
    await fireEvent.press(await screen.findByRole("tab", { name: "Lese ich gerade, 1 Buch" }));
    await fireEvent.press(await screen.findByRole("button", { name: "Aktionen im Regal für Momo" }));
    expect(screen.getByRole("button", { name: "Nach „Will ich lesen“ verschieben" })).toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("button", { name: "Buch beenden" }));

    expect(await screen.findByText("„Momo“ steht jetzt unter „Gelesen“.")).toBeOnTheScreen();
  });
});
