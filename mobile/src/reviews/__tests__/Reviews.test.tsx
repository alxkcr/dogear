import { act, fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { server } from "../../../test/server";
import { API, DUNE_ID, adasReview, bensReview, cleosSpoiler, page, serveDune, signInAs } from "../../../test/reviews";

describe("reviews on a book", () => {
  it("lists other readers' reviews with their rating and date", async () => {
    serveDune([bensReview]);
    await signInAs();
    await renderAt(`/books/${DUNE_ID}`);

    expect(await screen.findByText("The desert does the talking.")).toBeOnTheScreen();
    expect(screen.getByText("Ben")).toBeOnTheScreen();
    expect(screen.getByLabelText("4 of 5 stars")).toBeOnTheScreen();
    expect(screen.getByText("Nov 3, 2026")).toBeOnTheScreen();
  });

  it("keeps a spoiler hidden until the reader asks for it", async () => {
    serveDune([cleosSpoiler]);
    await signInAs();
    await renderAt(`/books/${DUNE_ID}`);

    expect(await screen.findByText("This review gives away the plot.")).toBeOnTheScreen();
    expect(screen.queryByText("Paul drinks the Water of Life.")).not.toBeOnTheScreen();

    await fireEvent.press(screen.getByRole("button", { name: "Show the spoiler in the review by Cleo" }));

    expect(screen.getByText("Paul drinks the Water of Life.")).toBeOnTheScreen();
    expect(screen.queryByText("This review gives away the plot.")).not.toBeOnTheScreen();
  });

  it("says when nobody has reviewed the book", async () => {
    serveDune([]);
    await signInAs();
    await renderAt(`/books/${DUNE_ID}`);

    expect(await screen.findByText("No one has reviewed this book yet.")).toBeOnTheScreen();
  });

  it("shows an error with a retry that recovers", async () => {
    let fail = true;
    serveDune();
    await signInAs();
    server.use(
      http.get(`${API}/books/${DUNE_ID}/reviews`, () =>
        fail ? new HttpResponse(null, { status: 503 }) : HttpResponse.json(page([bensReview])),
      ),
    );
    await renderAt(`/books/${DUNE_ID}`);
    expect(await screen.findByText("Couldn’t load the reviews.")).toBeOnTheScreen();

    fail = false;
    await fireEvent.press(screen.getByRole("button", { name: "Try again" }));

    expect(await screen.findByText("The desert does the talking.")).toBeOnTheScreen();
  });

  it("loads more reviews on request", async () => {
    serveDune();
    await signInAs();
    server.use(
      http.get(`${API}/books/${DUNE_ID}/reviews`, ({ request }) => {
        const number = Number(new URL(request.url).searchParams.get("page"));
        return HttpResponse.json({
          content: [number === 0 ? bensReview : cleosSpoiler],
          page: { size: 1, number, totalElements: 2, totalPages: 2 },
        });
      }),
    );
    await renderAt(`/books/${DUNE_ID}`);
    await screen.findByText("Ben");

    await fireEvent.press(screen.getByRole("button", { name: "Show more reviews" }));

    expect(await screen.findByText("Cleo")).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Show more reviews" })).not.toBeOnTheScreen();
  });

  it("shows the reader's own review apart from the others, with no way to report it", async () => {
    serveDune([adasReview, bensReview]);
    await signInAs({ review: adasReview });
    await renderAt(`/books/${DUNE_ID}`);

    expect(await screen.findByText("Your review")).toBeOnTheScreen();
    expect(await screen.findByText("Ben")).toBeOnTheScreen();
    expect(screen.getAllByText("Read it twice.")).toHaveLength(1);
    expect(screen.getByRole("button", { name: "Edit review" })).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Write a review" })).not.toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Report the review by Ben" })).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Report the review by Ada" })).not.toBeOnTheScreen();
  });

  it("offers no report on the reader's own review while it is still being looked up", async () => {
    let release = () => {};
    const lookedUp = new Promise<void>((resolve) => {
      release = resolve;
    });
    serveDune([adasReview, bensReview]);
    await signInAs();
    server.use(
      http.get(`${API}/me/reviews/${DUNE_ID}`, async () => {
        await lookedUp;
        return HttpResponse.json(adasReview);
      }),
    );
    await renderAt(`/books/${DUNE_ID}`);
    await screen.findByText("Reviews");
    await act(async () => new Promise((resolve) => setTimeout(resolve, 50)));

    expect(screen.queryByRole("button", { name: "Report the review by Ada" })).not.toBeOnTheScreen();

    release();
    expect(await screen.findByRole("button", { name: "Report the review by Ben" })).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Report the review by Ada" })).not.toBeOnTheScreen();
  });

  it("shows a guest the reviews, and asks them to log in before reporting one", async () => {
    serveDune([bensReview, cleosSpoiler]);
    await renderAt(`/books/${DUNE_ID}`);

    expect(await screen.findByText("The desert does the talking.")).toBeOnTheScreen();
    expect(screen.getByText("Ben")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Show the spoiler in the review by Cleo" })).toBeOnTheScreen();

    await fireEvent.press(screen.getByRole("button", { name: "Report the review by Ben" }));

    expect(await screen.findByText(/^Log in or create an account to/)).toBeOnTheScreen();
  });

  it("asks a guest to log in before writing a review", async () => {
    serveDune([bensReview]);
    await renderAt(`/books/${DUNE_ID}`);

    await fireEvent.press(await screen.findByRole("button", { name: "Write a review" }));

    expect(await screen.findByText("Log in or create an account to review “Dune”.")).toBeOnTheScreen();
  });

  it("speaks German", async () => {
    await act(async () => {
      await i18n.changeLanguage("de");
    });
    serveDune([cleosSpoiler]);
    await signInAs();
    await renderAt(`/books/${DUNE_ID}`);

    expect(await screen.findByText("Diese Rezension verrät etwas von der Handlung.")).toBeOnTheScreen();
    expect(screen.getByLabelText("2 von 5 Sternen")).toBeOnTheScreen();
    expect(screen.getByText("20.10.2026")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Rezension von Cleo melden" })).toBeOnTheScreen();
  });
});
