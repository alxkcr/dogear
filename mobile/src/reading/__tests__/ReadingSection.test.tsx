import { fireEvent, screen, within } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import { session } from "../../auth/session";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { setItemAsync } from "../../../test/secureStore";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const tokens = { accessToken: "access-1", refreshToken: "refresh-1" };
const HOUR = 60 * 60 * 1000;
const DAY = 24 * HOUR;

type Reading = {
  bookId: string;
  title: string;
  authors: { name: string }[];
  currentPage: number;
  totalPages: number;
  percentage: number;
  lastReadAt: string;
};

const ago = (ms: number) => new Date(Date.now() - ms).toISOString();

const dune: Reading = {
  bookId: "6f1c2a4e-0000-4000-8000-000000000001",
  title: "Dune",
  authors: [{ name: "Frank Herbert" }],
  currentPage: 120,
  totalPages: 535,
  percentage: 22,
  lastReadAt: ago(2 * HOUR),
};

const momo: Reading = {
  bookId: "6f1c2a4e-0000-4000-8000-000000000003",
  title: "Momo",
  authors: [{ name: "Michael Ende" }],
  currentPage: 0,
  totalPages: 304,
  percentage: 0,
  lastReadAt: ago(3 * DAY),
};

function serveReading(initial: Reading[]) {
  const state = {
    reading: initial.map((each) => ({ ...each })),
    down: false,
    progress: [] as unknown[],
    moves: [] as unknown[],
  };
  server.use(
    http.get(`${API}/me/recommendations`, () =>
      HttpResponse.json({ content: [], page: { size: 20, number: 0, totalElements: 0, totalPages: 0 } }),
    ),
    http.get(`${API}/me/reading`, ({ request }) => {
      if (request.headers.get("Authorization") !== "Bearer access-1") {
        return HttpResponse.json({}, { status: 401 });
      }
      if (state.down) {
        return new HttpResponse(null, { status: 503 });
      }
      return HttpResponse.json(state.reading);
    }),
    http.post(`${API}/me/shelf/:bookId/progress`, async ({ request, params }) => {
      const body = (await request.json()) as { currentPage: number };
      state.progress.push({ bookId: params.bookId, ...body });
      if (state.down) {
        return new HttpResponse(null, { status: 503 });
      }
      const book = state.reading.find((each) => each.bookId === params.bookId)!;
      book.currentPage = body.currentPage;
      book.percentage = Math.floor((body.currentPage * 100) / book.totalPages);
      book.lastReadAt = new Date().toISOString();
      state.reading = [book, ...state.reading.filter((each) => each !== book)];
      return HttpResponse.json(
        { id: "5e000000-0000-4000-8000-000000000001", outcome: "IN_PROGRESS", ...book },
        { status: 201 },
      );
    }),
    http.patch(`${API}/me/shelf/:bookId`, async ({ request, params }) => {
      const body = (await request.json()) as { status: string };
      state.moves.push({ bookId: params.bookId, ...body });
      if (state.down) {
        return new HttpResponse(null, { status: 503 });
      }
      const book = state.reading.find((each) => each.bookId === params.bookId)!;
      state.reading = state.reading.filter((each) => each !== book);
      return HttpResponse.json({ status: body.status, book: { id: book.bookId, title: book.title } });
    }),
  );
  return state;
}

async function openReading() {
  await setItemAsync("dogear.session", JSON.stringify(tokens));
  await renderAt("/home");
}

describe("the reading section on Home", () => {
  it("lists the books being read as cards with page and percentage, latest first", async () => {
    serveReading([dune, momo]);
    await openReading();

    const rows = await screen.findAllByRole("button", { name: /^Update progress of/ });
    expect(rows.map((row) => row.props.accessibilityLabel)).toEqual([
      "Update progress of Dune, Frank Herbert, page 120 of 535, 22%, Last read 2 hours ago",
      "Update progress of Momo, Michael Ende, page 0 of 304, 0%, Last read 3 days ago",
    ]);
    expect(within(rows[0]!).getByText("Dune")).toBeOnTheScreen();
    expect(within(rows[0]!).getByText("Page 120 of 535 · 22%")).toBeOnTheScreen();
    expect(screen.getByRole("header", { name: "Reading now" })).toBeOnTheScreen();
  });

  it("saves the page reached in two taps and moves the book to the top", async () => {
    const state = serveReading([dune, momo]);
    await openReading();

    await fireEvent.press(await screen.findByRole("button", { name: /^Update progress of Momo/ }));
    expect(screen.getByRole("header", { name: "Momo" })).toBeOnTheScreen();
    await fireEvent.changeText(screen.getByLabelText("Page you reached"), "76");
    await fireEvent.press(screen.getByRole("button", { name: "Save page" }));

    expect(await screen.findByText("Saved page 76 of “Momo”.")).toBeOnTheScreen();
    expect(state.progress).toEqual([{ bookId: momo.bookId, currentPage: 76 }]);
    expect(screen.queryByLabelText("Page you reached")).not.toBeOnTheScreen();
    await screen.findByRole("button", { name: /^Update progress of Momo, Michael Ende, page 76 of 304, 25%, Last read just now/ });
    const rows = screen.getAllByRole("button", { name: /^Update progress of/ });
    expect(rows.map((row) => row.props.accessibilityLabel.split(",")[0])).toEqual([
      "Update progress of Momo",
      "Update progress of Dune",
    ]);
  });

  it("asks for a page within the book before saving", async () => {
    const state = serveReading([dune]);
    await openReading();

    await fireEvent.press(await screen.findByRole("button", { name: /^Update progress of Dune/ }));
    await fireEvent.press(screen.getByRole("button", { name: "Save page" }));
    expect(screen.getByText("Enter a page from 0 to 535.")).toBeOnTheScreen();
    await fireEvent.changeText(screen.getByLabelText("Page you reached"), "536");
    expect(screen.queryByText("Enter a page from 0 to 535.")).not.toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("button", { name: "Save page" }));

    expect(screen.getByText("Enter a page from 0 to 535.")).toBeOnTheScreen();
    expect(state.progress).toEqual([]);
  });

  it("finishes the book from the same sheet", async () => {
    const state = serveReading([dune, momo]);
    await openReading();

    await fireEvent.press(await screen.findByRole("button", { name: /^Update progress of Dune/ }));
    await fireEvent.press(screen.getByRole("button", { name: "Finish book" }));

    expect(await screen.findByText("Finished “Dune”. It’s on your shelf under “Read”.")).toBeOnTheScreen();
    expect(state.moves).toEqual([{ bookId: dune.bookId, status: "READ" }]);
    await screen.findByRole("button", { name: /^Update progress of Momo/ });
    expect(screen.queryByRole("button", { name: /^Update progress of Dune/ })).not.toBeOnTheScreen();
  });

  it("keeps the sheet and the typed page when saving fails", async () => {
    const state = serveReading([dune]);
    await openReading();

    await fireEvent.press(await screen.findByRole("button", { name: /^Update progress of Dune/ }));
    state.down = true;
    await fireEvent.changeText(screen.getByLabelText("Page you reached"), "130");
    await fireEvent.press(screen.getByRole("button", { name: "Save page" }));

    expect(await screen.findByText("Couldn’t save that. Check your connection and try again.")).toBeOnTheScreen();
    expect(screen.getByLabelText("Page you reached")).toHaveDisplayValue("130");

    state.down = false;
    await fireEvent.press(screen.getByRole("button", { name: "Save page" }));
    expect(await screen.findByText("Saved page 130 of “Dune”.")).toBeOnTheScreen();
  });

  it("says that started books show up here when nothing is being read", async () => {
    serveReading([]);
    await openReading();

    expect(await screen.findByText("Nothing on the go")).toBeOnTheScreen();
    expect(screen.getByText("Books you start show up here with the page you reached.")).toBeOnTheScreen();
    expect(screen.getByRole("header", { name: "Recommended for you" })).toBeOnTheScreen();
  });

  it("shows an error with a retry that recovers", async () => {
    const state = serveReading([dune]);
    state.down = true;
    await openReading();

    expect(await screen.findByText("Couldn’t load the books you’re reading")).toBeOnTheScreen();
    state.down = false;
    await fireEvent.press(screen.getAllByRole("button", { name: "Try again" })[0]!);

    expect(await screen.findByRole("button", { name: /^Update progress of Dune/ })).toBeOnTheScreen();
  });

  it("is left out for a guest", async () => {
    server.use(
      http.get(`${API}/genres/:genre/books`, () =>
        HttpResponse.json({ content: [], page: { size: 20, number: 0, totalElements: 0, totalPages: 0 } }),
      ),
    );
    await renderAt("/home");

    expect(await screen.findByRole("header", { name: "Top-rated books" })).toBeOnTheScreen();
    expect(screen.queryByRole("header", { name: "Reading now" })).not.toBeOnTheScreen();
  });

  it("opens on Home with the books being read for a signed-in reader", async () => {
    serveReading([dune]);
    await setItemAsync("dogear.session", JSON.stringify(tokens));
    await session.restore();
    await renderAt("/");

    expect(await screen.findByRole("button", { name: /^Update progress of Dune/ })).toBeOnTheScreen();
  });

  it("speaks German", async () => {
    await i18n.changeLanguage("de");
    serveReading([dune]);
    await openReading();

    await fireEvent.press(
      await screen.findByRole("button", {
        name: /^Fortschritt bei Dune eintragen, Frank Herbert, Seite 120 von 535, 22\s%, Zuletzt gelesen vor 2 Stunden$/,
      }),
    );
    await fireEvent.changeText(screen.getByLabelText("Erreichte Seite"), "600");
    await fireEvent.press(screen.getByRole("button", { name: "Seite speichern" }));
    expect(screen.getByText("Gib eine Seite von 0 bis 535 ein.")).toBeOnTheScreen();
    await fireEvent.changeText(screen.getByLabelText("Erreichte Seite"), "200");
    await fireEvent.press(screen.getByRole("button", { name: "Seite speichern" }));

    expect(await screen.findByText("Seite 200 von „Dune“ gespeichert.")).toBeOnTheScreen();
  });
});
