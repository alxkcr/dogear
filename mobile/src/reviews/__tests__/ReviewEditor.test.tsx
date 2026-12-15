import { act, fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import { Alert, type AlertButton } from "react-native";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { server } from "../../../test/server";
import { API, DUNE_ID, adasReview, dune, bensReview, problem, reader, serveDune, signInAs } from "../../../test/reviews";

async function openEditor(button = "Write a review") {
  await renderAt(`/books/${DUNE_ID}`);
  await fireEvent.press(await screen.findByRole("button", { name: button }));
}

function acceptReviews(method: "post" | "put") {
  const sent: unknown[] = [];
  const url = method === "post" ? `${API}/books/${DUNE_ID}/reviews` : `${API}/me/reviews/${DUNE_ID}`;
  server.use(
    http[method](url, async ({ request }) => {
      const body = (await request.json()) as object;
      sent.push(body);
      return HttpResponse.json({ ...adasReview, ...body }, { status: method === "post" ? 201 : 200 });
    }),
  );
  return sent;
}

describe("writing a review", () => {
  it("posts a rating with text and a spoiler flag, then shows it on the book", async () => {
    serveDune([bensReview]);
    await signInAs();
    const sent = acceptReviews("post");
    await openEditor();

    await fireEvent.press(await screen.findByRole("radio", { name: "4 stars" }));
    await fireEvent.changeText(screen.getByLabelText("Review"), "Spice and sand.");
    await fireEvent.press(screen.getByRole("switch", { name: "Contains spoilers" }));
    await fireEvent.press(screen.getByRole("button", { name: "Post review" }));

    expect(await screen.findByText("Your review")).toBeOnTheScreen();
    expect(screen.getByText("Spice and sand.")).toBeOnTheScreen();
    expect(screen.getByText("Marked as a spoiler")).toBeOnTheScreen();
    expect(sent).toEqual([{ rating: 4, text: "Spice and sand.", spoiler: true }]);
  });

  it("asks for a rating before posting", async () => {
    serveDune();
    await signInAs();
    const sent = acceptReviews("post");
    await openEditor();

    await fireEvent.press(await screen.findByRole("button", { name: "Post review" }));

    expect(screen.getByText("Choose a rating from 1 to 5 stars.")).toBeOnTheScreen();
    expect(sent).toEqual([]);
  });

  it("keeps what the reader wrote when the review can't be sent", async () => {
    serveDune();
    await signInAs();
    server.use(http.post(`${API}/books/${DUNE_ID}/reviews`, () => HttpResponse.error()));
    await openEditor();

    await fireEvent.press(await screen.findByRole("radio", { name: "2 stars" }));
    await fireEvent.changeText(screen.getByLabelText("Review"), "Too much sand.");
    await fireEvent.press(screen.getByRole("button", { name: "Post review" }));

    expect(await screen.findByText("Can’t reach Dogear. Check your connection and try again.")).toBeOnTheScreen();
    expect(screen.getByLabelText("Review").props.value).toBe("Too much sand.");
    expect(screen.getByRole("radio", { name: "2 stars" })).toBeChecked();
  });

  it("updates the rating summary of a book that was opened by its Open Library ID", async () => {
    serveDune();
    await signInAs();
    const sent = acceptReviews("post");
    server.use(
      http.get(`${API}/books/open-library/works/OL893415W`, () =>
        HttpResponse.json({ ...dune, averageRating: 4, reviewCount: 1 + sent.length }),
      ),
    );
    await renderAt("/books/OL893415W");
    expect(await screen.findByText("1 review")).toBeOnTheScreen();
    await fireEvent.press(await screen.findByRole("button", { name: "Write a review" }));

    await fireEvent.press(await screen.findByRole("radio", { name: "4 stars" }));
    await fireEvent.press(screen.getByRole("button", { name: "Post review" }));

    expect(await screen.findByText("2 reviews")).toBeOnTheScreen();
  });

  it("loads the reader's review when the book turns out to be reviewed already", async () => {
    let existing: object | undefined;
    serveDune();
    await signInAs();
    server.use(
      http.get(`${API}/me/reviews/${DUNE_ID}`, () => (existing ? HttpResponse.json(existing) : problem("review-not-found", 404))),
      http.post(`${API}/books/${DUNE_ID}/reviews`, () => {
        existing = adasReview;
        return problem("review-already-exists", 409);
      }),
    );
    await openEditor();

    await fireEvent.press(await screen.findByRole("radio", { name: "2 stars" }));
    await fireEvent.press(screen.getByRole("button", { name: "Post review" }));

    expect(await screen.findByRole("button", { name: "Save review" })).toBeOnTheScreen();
    expect(screen.getByRole("radio", { name: "5 stars" })).toBeChecked();
    expect(screen.getByLabelText("Review").props.value).toBe("Read it twice.");
  });

  it("offers a new review when the one being deleted is already gone", async () => {
    const alert = jest.spyOn(Alert, "alert").mockImplementation(() => {});
    let gone = false;
    serveDune([adasReview]);
    await signInAs();
    server.use(
      http.get(`${API}/me/reviews/${DUNE_ID}`, () => (gone ? problem("review-not-found", 404) : HttpResponse.json(adasReview))),
      http.delete(`${API}/me/reviews/${DUNE_ID}`, () => {
        gone = true;
        return problem("review-not-found", 404);
      }),
    );
    await openEditor("Edit review");

    await fireEvent.press(await screen.findByRole("button", { name: "Delete review" }));
    const buttons = alert.mock.calls[0]?.[2] as AlertButton[];
    await act(async () => buttons[1]?.onPress?.());

    expect(await screen.findByRole("button", { name: "Post review" })).toBeOnTheScreen();
    alert.mockRestore();
  });

  it("edits the reader's own review", async () => {
    serveDune([adasReview]);
    await signInAs({ review: adasReview });
    const sent = acceptReviews("put");
    await openEditor("Edit review");

    expect(await screen.findByRole("radio", { name: "5 stars" })).toBeChecked();
    expect(screen.getByLabelText("Review").props.value).toBe("Read it twice.");
    await fireEvent.press(screen.getByRole("radio", { name: "3 stars" }));
    await fireEvent.press(screen.getByRole("button", { name: "Save review" }));

    expect(await screen.findByLabelText("3 of 5 stars")).toBeOnTheScreen();
    expect(sent).toEqual([{ rating: 3, text: "Read it twice.", spoiler: false }]);
  });

  it("deletes the review after the reader confirms", async () => {
    const alert = jest.spyOn(Alert, "alert").mockImplementation(() => {});
    let deleted = 0;
    serveDune([adasReview]);
    await signInAs({ review: adasReview });
    server.use(
      http.delete(`${API}/me/reviews/${DUNE_ID}`, () => {
        deleted += 1;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    await openEditor("Edit review");

    await fireEvent.press(await screen.findByRole("button", { name: "Delete review" }));

    expect(deleted).toBe(0);
    const [title, body, buttons] = alert.mock.calls[0] as [string, string, AlertButton[]];
    expect(title).toBe("Delete your review of “Dune”?");
    expect(body).toBe("The rating and the text are removed for good.");
    expect(buttons.map((button) => button.text)).toEqual(["Keep review", "Delete review"]);

    await act(async () => buttons[1]?.onPress?.());

    expect(await screen.findByRole("button", { name: "Write a review" })).toBeOnTheScreen();
    expect(deleted).toBe(1);
    alert.mockRestore();
  });

  it("tells an unverified reader why they can't review and resends the verification email", async () => {
    const resent: unknown[] = [];
    serveDune();
    await signInAs({ profile: { ...reader, emailVerified: false } });
    server.use(
      http.post(`${API}/auth/verify-email/resend`, async ({ request }) => {
        resent.push(await request.json());
        return HttpResponse.json({}, { status: 202 });
      }),
    );
    await openEditor();

    expect(await screen.findByRole("header", { name: "Confirm your email first" })).toBeOnTheScreen();
    expect(
      screen.getByText(
        "Only readers with a confirmed email can write reviews. Open the link in the email sent to ada@example.com.",
      ),
    ).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Post review" })).not.toBeOnTheScreen();

    await fireEvent.press(screen.getByRole("button", { name: "Resend email" }));

    expect(await screen.findByText("Email sent to ada@example.com.")).toBeOnTheScreen();
    expect(resent).toEqual([{ email: "ada@example.com" }]);
  });

  it("says when the email is still unconfirmed, and shows the form once it is confirmed", async () => {
    let verified = false;
    serveDune();
    await signInAs();
    server.use(http.get(`${API}/me`, () => HttpResponse.json({ ...reader, emailVerified: verified })));
    await openEditor();
    await screen.findByRole("header", { name: "Confirm your email first" });

    await fireEvent.press(screen.getByRole("button", { name: "I’ve confirmed it" }));
    expect(
      await screen.findByText("That email isn’t confirmed yet. Open the link in the email, then try again."),
    ).toBeOnTheScreen();

    verified = true;
    await fireEvent.press(screen.getByRole("button", { name: "I’ve confirmed it" }));

    expect(await screen.findByRole("button", { name: "Post review" })).toBeOnTheScreen();
  });

  it("explains the verification when the API turns the review down for it", async () => {
    let verified = true;
    serveDune();
    await signInAs();
    server.use(
      http.get(`${API}/me`, () => HttpResponse.json({ ...reader, emailVerified: verified })),
      http.post(`${API}/books/${DUNE_ID}/reviews`, () => {
        verified = false;
        return problem("email-not-verified", 403);
      }),
    );
    await openEditor();

    await fireEvent.press(await screen.findByRole("radio", { name: "4 stars" }));
    await fireEvent.press(screen.getByRole("button", { name: "Post review" }));

    expect(await screen.findByRole("header", { name: "Confirm your email first" })).toBeOnTheScreen();
  });

  it("says that a book has to be started before it can be reviewed", async () => {
    serveDune();
    await signInAs({ shelfStatus: "WANT_TO_READ" });
    await openEditor();

    expect(await screen.findByRole("header", { name: "Start the book first" })).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Post review" })).not.toBeOnTheScreen();
  });

  it("speaks German", async () => {
    await act(async () => {
      await i18n.changeLanguage("de");
    });
    serveDune();
    await signInAs();
    await openEditor("Rezension schreiben");

    expect(await screen.findByRole("radio", { name: "1 Stern" })).toBeOnTheScreen();
    expect(screen.getByRole("switch", { name: "Enthält Spoiler" })).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Rezension veröffentlichen" })).toBeOnTheScreen();
  });
});
