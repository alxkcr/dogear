import { act, fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { server } from "../../../test/server";
import { API, DUNE_ID, bensReview, problem, reader, serveDune, signInAs } from "../../../test/reviews";

async function openReport(button = "Report the review by Ben") {
  serveDune([bensReview]);
  await renderAt(`/books/${DUNE_ID}`);
  await fireEvent.press(await screen.findByRole("button", { name: button }));
}

describe("reporting a review", () => {
  it("sends the reason and confirms the report", async () => {
    const reports: unknown[] = [];
    await signInAs();
    server.use(
      http.post(`${API}/reviews/r-ben/reports`, async ({ request }) => {
        reports.push(await request.json());
        return new HttpResponse(null, { status: 204 });
      }),
    );
    await openReport();

    expect(await screen.findByRole("header", { name: "Report the review by Ben" })).toBeOnTheScreen();
    await fireEvent.changeText(screen.getByLabelText("Reason"), "It insults other readers.");
    await fireEvent.press(screen.getByRole("button", { name: "Send report" }));

    expect(await screen.findByRole("header", { name: "Report sent" })).toBeOnTheScreen();
    expect(reports).toEqual([{ reason: "It insults other readers." }]);

    await fireEvent.press(screen.getByRole("button", { name: "Back to the book" }));

    expect(await screen.findByRole("header", { name: "Dune" })).toBeOnTheScreen();
  });

  it("asks for a reason before sending", async () => {
    const reports: unknown[] = [];
    await signInAs();
    server.use(
      http.post(`${API}/reviews/r-ben/reports`, async ({ request }) => {
        reports.push(await request.json());
        return new HttpResponse(null, { status: 204 });
      }),
    );
    await openReport();

    await fireEvent.changeText(await screen.findByLabelText("Reason"), "   ");
    await fireEvent.press(screen.getByRole("button", { name: "Send report" }));

    expect(screen.getByText("Say what’s wrong with the review.")).toBeOnTheScreen();
    expect(reports).toEqual([]);
  });

  it("says when the reader has already reported the review", async () => {
    await signInAs();
    server.use(http.post(`${API}/reviews/r-ben/reports`, () => problem("review-already-reported", 409)));
    await openReport();

    await fireEvent.changeText(await screen.findByLabelText("Reason"), "Spam.");
    await fireEvent.press(screen.getByRole("button", { name: "Send report" }));

    expect(await screen.findByText("You’ve already reported this review.")).toBeOnTheScreen();
    expect(screen.getByLabelText("Reason").props.value).toBe("Spam.");
  });

  it("tells an unverified reader why they can't report", async () => {
    await signInAs({ profile: { ...reader, emailVerified: false } });
    await openReport();

    expect(await screen.findByRole("header", { name: "Confirm your email first" })).toBeOnTheScreen();
    expect(
      screen.getByText(
        "Only readers with a confirmed email can report reviews. Open the link in the email sent to ada@example.com.",
      ),
    ).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Resend email" })).toBeOnTheScreen();
    expect(screen.queryByRole("button", { name: "Send report" })).not.toBeOnTheScreen();
  });

  it("asks a guest to log in first", async () => {
    await renderAt("/report-review?reviewId=r-ben");

    expect(await screen.findByText("Report the review by Unnamed reader")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Log in" })).toBeOnTheScreen();
  });

  it("speaks German", async () => {
    await act(async () => {
      await i18n.changeLanguage("de");
    });
    await signInAs();
    await openReport("Rezension von Ben melden");

    expect(await screen.findByRole("header", { name: "Rezension von Ben melden" })).toBeOnTheScreen();
    expect(screen.getByLabelText("Grund")).toBeOnTheScreen();
    expect(screen.getByRole("button", { name: "Meldung senden" })).toBeOnTheScreen();
  });
});
