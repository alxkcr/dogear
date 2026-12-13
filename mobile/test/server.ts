import { http, HttpResponse } from "msw";
import { setupServer } from "msw/node";

const noReviews = { content: [], page: { size: 20, number: 0, totalElements: 0, totalPages: 0 } };

export const server = setupServer(
  http.get("http://api.test/api/v1/books/:bookId/reviews", () => HttpResponse.json(noReviews)),
);
