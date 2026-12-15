import { fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import { renderAt } from "../../../test/render";
import { peekSecureStore } from "../../../test/secureStore";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const DUNE_ID = "6f1c2a4e-0000-4000-8000-000000000001";

const dune = { id: DUNE_ID, title: "Dune", authors: [{ name: "Frank Herbert" }], genres: [], subjects: [] };
const noEditions = { content: [], page: { size: 20, number: 0, totalElements: 0, totalPages: 0 } };
const tokens = { accessToken: "access-1", refreshToken: "refresh-1", tokenType: "Bearer", expiresIn: 900 };
const profile = { displayName: "Ada", email: "ada@example.com", emailVerified: true, favoriteGenres: [] };

function serveDune() {
  server.use(
    http.get(`${API}/books/${DUNE_ID}`, () => HttpResponse.json(dune)),
    http.get(`${API}/books/${DUNE_ID}/editions`, () => HttpResponse.json(noEditions)),
  );
}

function serveShelf() {
  const shelved: unknown[] = [];
  server.use(
    http.get(`${API}/me`, () => HttpResponse.json(profile)),
    http.get(`${API}/me/shelf/${DUNE_ID}`, () => HttpResponse.json({ title: "Shelf entry not found" }, { status: 404 })),
    http.post(`${API}/me/shelf`, async ({ request }) => {
      if (request.headers.get("Authorization") !== "Bearer access-1") {
        return HttpResponse.json({}, { status: 401 });
      }
      const body = await request.json();
      shelved.push(body);
      return HttpResponse.json({ status: "WANT_TO_READ", book: dune }, { status: 201 });
    }),
  );
  return shelved;
}

describe("sign-in prompt", () => {
  it("asks a guest to log in when shelving, then shelves the book", async () => {
    serveDune();
    const shelved = serveShelf();
    server.use(
      http.post(`${API}/auth/login`, async ({ request }) => {
        const body = (await request.json()) as { email: string; password: string };
        return body.password === "quiet-lantern-47"
          ? HttpResponse.json(tokens)
          : HttpResponse.json({ type: "https://api.usedogear.com/problems/invalid-credentials" }, { status: 401 });
      }),
    );
    await renderAt(`/books/${DUNE_ID}`);

    await fireEvent.press(await screen.findByRole("button", { name: "Want to read" }));

    expect(await screen.findByText("Log in or create an account to put “Dune” on your shelf.")).toBeOnTheScreen();
    await fireEvent.changeText(screen.getByLabelText("Email"), "ada@example.com");
    await fireEvent.changeText(screen.getByLabelText("Password"), "quiet-lantern-47");
    await fireEvent.press(screen.getByRole("button", { name: "Log in" }));

    expect(await screen.findByText("On your shelf: Want to read")).toBeOnTheScreen();
    expect(screen.getByRole("header", { name: "Dune" })).toBeOnTheScreen();
    expect(shelved).toEqual([{ bookId: DUNE_ID, status: "WANT_TO_READ" }]);
    expect(JSON.parse(peekSecureStore("dogear.session") ?? "{}")).toMatchObject({ refreshToken: "refresh-1" });
  });
});
