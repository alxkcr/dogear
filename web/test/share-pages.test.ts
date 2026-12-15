import { afterAll, beforeAll, beforeEach, describe, expect, it } from "vitest";
import { startFakeApi, startSite, type FakeApi, type Site } from "./harness";

const DUNE_ID = "6f1c2a4e-0000-4000-8000-000000000001";
const ADA_ID = "1b9d6bcd-bbfd-4b2d-9b5d-ab8dfbbd4bed";

const dune = {
  id: DUNE_ID,
  title: "Dune",
  authors: [{ id: "a1", name: "Frank Herbert" }],
  description: "Set on the desert planet Arrakis, Dune is the story of the boy Paul Atreides.",
  firstPublishYear: 1965,
  cover: { medium: "https://covers.test/dune-M.jpg", large: "https://covers.test/dune-L.jpg" },
  averageRating: 4.25,
  reviewCount: 12,
};

const shelved = (id: string, title: string, author: string) => ({
  book: { id, title, authors: [{ id: `${id}-a`, name: author }], cover: { medium: `https://covers.test/${id}-M.jpg` } },
  addedAt: "2026-03-01T10:00:00Z",
  updatedAt: "2026-03-02T10:00:00Z",
});

const ada = {
  displayName: "Ada",
  shelves: {
    WANT_TO_READ: [shelved("b3", "Middlemarch", "George Eliot")],
    READING: [shelved("b1", "Dune", "Frank Herbert")],
    READ: [shelved("b2", "Emma", "Jane Austen")],
    DID_NOT_FINISH: [],
  },
  reviews: [],
  booksReadPerYear: [
    { year: 2026, booksRead: 12 },
    { year: 2025, booksRead: 1 },
  ],
};

let api: FakeApi;
let site: Site;

beforeAll(async () => {
  api = await startFakeApi();
  site = await startSite({ DOGEAR_API_URL: api.url });
});

beforeEach(() => {
  api.reset();
});

afterAll(async () => {
  await site?.close();
  await api?.close();
});

function main(html: string) {
  return html.slice(html.indexOf("<main"), html.indexOf("</main>"));
}

function meta(html: string, key: string) {
  const match = html.match(new RegExp(`<meta (?:property|name)="${key}" content="([^"]*)"`));
  return match?.[1];
}

function profileNotFound() {
  api.respondJson(
    `/api/v1/profiles/${ADA_ID}`,
    { type: "https://api.usedogear.com/problems/profile-not-found", title: "Profile not found", status: 404 },
    404,
  );
}

describe("a shared book link without the app", () => {
  it("shows the cover, title, authors, rating and description", async () => {
    api.respondJson(`/api/v1/books/${DUNE_ID}`, dune);

    const response = await site.get(`/books/${DUNE_ID}`);
    const html = await response.text();

    expect(response.status).toBe(200);
    expect(html).toContain('<html lang="en"');
    expect(main(html)).toMatch(/<h1[^>]*>Dune<\/h1>/);
    expect(main(html)).toContain("Frank Herbert");
    expect(main(html)).toMatch(/<img[^>]*src="https:\/\/covers\.test\/dune-L\.jpg"[^>]*alt="Cover of Dune"/);
    expect(main(html)).toContain("Rated 4.3 from 12 reviews");
    expect(main(html)).toContain("the boy Paul Atreides");
  });

  it("previews the cover in messengers with Open Graph and Twitter card tags", async () => {
    api.respondJson(`/api/v1/books/${DUNE_ID}`, dune);

    const html = await (await site.get(`/books/${DUNE_ID}`)).text();

    expect(meta(html, "og:title")).toBe("Dune by Frank Herbert");
    expect(meta(html, "og:description")).toContain("the boy Paul Atreides");
    expect(meta(html, "og:image")).toBe("https://covers.test/dune-L.jpg");
    expect(meta(html, "og:image:alt")).toBe("Cover of Dune");
    expect(meta(html, "og:url")).toBe(`https://usedogear.com/books/${DUNE_ID}`);
    expect(meta(html, "og:type")).toBe("book");
    expect(meta(html, "twitter:card")).toBe("summary");
    expect(meta(html, "twitter:title")).toBe("Dune by Frank Herbert");
    expect(meta(html, "twitter:image")).toBe("https://covers.test/dune-L.jpg");
  });

  it("offers to open the book in Dogear and to get the app", async () => {
    api.respondJson(`/api/v1/books/${DUNE_ID}`, dune);

    const html = main(await (await site.get(`/books/${DUNE_ID}`)).text());

    expect(html).toMatch(new RegExp(`<a[^>]*href="dogear://books/${DUNE_ID}"[^>]*>Open in Dogear</a>`));
    expect(html).toContain("Don’t have Dogear yet? Get the app:");
    expect(html).toContain("App Store");
    expect(html).toContain("Google Play");
  });

  it("can be cached for a few minutes", async () => {
    api.respondJson(`/api/v1/books/${DUNE_ID}`, dune);

    const response = await site.get(`/books/${DUNE_ID}`);

    expect(response.headers.get("cache-control")).toBe("public, max-age=300");
  });

  it("says when a book has no reviews and falls back to the Dogear image without a cover", async () => {
    api.respondJson(`/api/v1/books/${DUNE_ID}`, { ...dune, cover: undefined, averageRating: undefined, reviewCount: 0 });

    const html = await (await site.get(`/books/${DUNE_ID}`)).text();

    expect(main(html)).toContain("No reviews yet");
    expect(meta(html, "og:image")).toBe("https://usedogear.com/og/landing-en.png");
    expect(meta(html, "twitter:card")).toBe("summary_large_image");
  });

  it("returns 404 for an unknown book", async () => {
    const response = await site.get(`/books/${DUNE_ID}`);
    const html = await response.text();

    expect(response.status).toBe(404);
    expect(main(html)).toMatch(/<h1[^>]*>Couldn’t find this book<\/h1>/);
    expect(response.headers.get("x-robots-tag")).toBe("noindex");
  });

  it("returns 404 for a link that isn't a book ID, without asking the API", async () => {
    const response = await site.get("/books/not-a-book");

    expect(response.status).toBe(404);
    expect(api.requests).toEqual([]);
  });

  it("says Dogear can't be reached when the API is down", async () => {
    api.respondJson(`/api/v1/books/${DUNE_ID}`, { status: 500, title: "Internal Server Error" }, 500);

    const response = await site.get(`/books/${DUNE_ID}`);

    expect(response.status).toBe(503);
    expect(main(await response.text())).toMatch(/<h1[^>]*>Couldn’t load this book<\/h1>/);
    expect(response.headers.get("cache-control")).toBe("no-store");
  });

  it("sends German readers to the German page", async () => {
    const response = await site.get(`/books/${DUNE_ID}`, { "Accept-Language": "de-DE,de;q=0.9" });

    expect(response.status).toBe(302);
    expect(response.headers.get("location")).toBe(`/de/books/${DUNE_ID}`);
  });

  it("shows the German page in German", async () => {
    api.respondJson(`/api/v1/books/${DUNE_ID}`, dune);

    const html = await (await site.get(`/de/books/${DUNE_ID}`)).text();

    expect(html).toContain('<html lang="de"');
    expect(main(html)).toContain("Bewertet mit 4,3 aus 12 Rezensionen");
    expect(main(html)).toMatch(/<a[^>]*>In Dogear öffnen<\/a>/);
    expect(meta(html, "og:title")).toBe("Dune von Frank Herbert");
    expect(meta(html, "og:url")).toBe(`https://usedogear.com/de/books/${DUNE_ID}`);
  });
});

describe("a shared profile link without the app", () => {
  it("shows the shelves and the books read each year", async () => {
    api.respondJson(`/api/v1/profiles/${ADA_ID}`, ada);

    const response = await site.get(`/u/${ADA_ID}`);
    const html = main(await response.text());

    expect(response.status).toBe(200);
    expect(html).toMatch(/<h1[^>]*>Ada<\/h1>/);
    expect(html).toContain("2026: 12 books read");
    expect(html).toContain("2025: 1 book read");
    expect(html).toMatch(/<h2[^>]*>Reading<\/h2>/);
    expect(html).toMatch(/<h2[^>]*>Want to read<\/h2>/);
    expect(html).toMatch(/<h2[^>]*>Read<\/h2>/);
    expect(html).not.toMatch(/<h2[^>]*>Didn’t finish<\/h2>/);
    expect(html).toMatch(/<a[^>]*href="\/books\/b2"[^>]*>[\s\S]*Emma/);
    expect(html).toContain("Jane Austen");
  });

  it("previews the profile with Open Graph and Twitter card tags and offers the app", async () => {
    api.respondJson(`/api/v1/profiles/${ADA_ID}`, ada);

    const html = await (await site.get(`/u/${ADA_ID}`)).text();

    expect(meta(html, "og:title")).toBe("Ada’s shelves on Dogear");
    expect(meta(html, "og:description")).toBe("Reading Dune. 12 books read in 2026.");
    expect(meta(html, "og:image")).toBe("https://covers.test/b1-M.jpg");
    expect(meta(html, "og:image:alt")).toBe("Cover of Dune");
    expect(meta(html, "og:url")).toBe(`https://usedogear.com/u/${ADA_ID}`);
    expect(meta(html, "og:type")).toBe("profile");
    expect(meta(html, "twitter:card")).toBe("summary");
    expect(main(html)).toMatch(new RegExp(`<a[^>]*href="dogear://u/${ADA_ID}"[^>]*>Open in Dogear</a>`));
  });

  it("returns the same 404 for private and unknown profiles", async () => {
    profileNotFound();

    const response = await site.get(`/u/${ADA_ID}`);
    const html = await response.text();

    expect(response.status).toBe(404);
    expect(main(html)).toMatch(/<h1[^>]*>This profile isn’t public<\/h1>/);
    expect(meta(html, "og:title")).not.toContain("Ada");
  });

  it("shows the German profile in German", async () => {
    api.respondJson(`/api/v1/profiles/${ADA_ID}`, ada);

    const html = await (await site.get(`/de/u/${ADA_ID}`)).text();

    expect(main(html)).toContain("2026: 12 Bücher gelesen");
    expect(main(html)).toMatch(/<h2[^>]*>Lese ich gerade<\/h2>/);
    expect(meta(html, "og:title")).toBe("Adas Regal auf Dogear");
    expect(meta(html, "og:description")).toBe("Liest gerade Dune. 2026: 12 Bücher gelesen.");
  });
});
