import { afterAll, beforeAll, beforeEach, describe, expect, it } from "vitest";
import { startFakeApi, startSite, type FakeApi, type Site } from "./harness";

const APP_STORE_URL = "https://apps.apple.com/app/dogear/id123";
const PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.usedogear.app";
const CLASSICS = "/api/v1/genres/CLASSICS/books";

const middlemarch = {
  id: "8d0c8f4e-0c5f-4d55-9d36-1b0f3c1e0a11",
  title: "Middlemarch",
  authors: [{ id: "1b6f0b6c-3a54-4f2e-8a6b-6f3f8f8a7c01", name: "George Eliot" }],
  firstPublishYear: 1871,
  genres: ["CLASSICS"],
  cover: {
    medium: "https://covers.usedogear.com/8231856-M.jpg",
    large: "https://covers.usedogear.com/8231856-L.jpg",
  },
};
const withoutCover = { ...middlemarch, id: "0f0e3f1a-8f4c-4bb5-a1f3-3b0d1c2e4f50", title: "Stoner", cover: null };

function page(content: unknown[]) {
  return { content, page: { number: 0, size: 24, totalElements: content.length, totalPages: 1 } };
}

let api: FakeApi;
let site: Site;

beforeAll(async () => {
  api = await startFakeApi();
  site = await startSite({ DOGEAR_API_URL: api.url, APP_STORE_URL, PLAY_STORE_URL });
});

afterAll(async () => {
  await site?.close();
  await api?.close();
});

beforeEach(() => {
  api.reset();
  api.respondJson(CLASSICS, page([middlemarch, withoutCover]));
});

describe("the English landing page", () => {
  it("is served at the root in English", async () => {
    const response = await site.get("/", { "Accept-Language": "en-GB,en;q=0.9" });
    const html = await response.text();

    expect(response.status).toBe(200);
    expect(response.headers.get("content-type")).toContain("text/html");
    expect(html).toContain('<html lang="en"');
    expect(html).toContain("Know the page you’re on in every book.");
  });

  it("links to both stores and the GitHub repository", async () => {
    const html = await (await site.get("/")).text();

    expect(html).toContain(`href="${APP_STORE_URL}"`);
    expect(html).toContain(`href="${PLAY_STORE_URL.replace("&", "&amp;")}"`);
    expect(html).toContain('href="https://github.com/alxkcr/dogear"');
  });

  it("has its own title, description, Open Graph tags and language alternates", async () => {
    const html = await (await site.get("/")).text();

    expect(html).toMatch(/<title>Dogear: [^<]+<\/title>/);
    expect(html).toMatch(/<meta name="description" content="[^"]{50,}"/);
    expect(html).toContain('<meta property="og:title"');
    expect(html).toContain('<meta property="og:image" content="https://usedogear.com/og/landing-en.png"');
    expect(html).toContain('<link rel="canonical" href="https://usedogear.com/"');
    expect(html).toContain('<link rel="alternate" hreflang="de" href="https://usedogear.com/de/"');
    expect(html).toContain('<link rel="alternate" hreflang="x-default" href="https://usedogear.com/"');
  });

  it("shows covers read from the API, skipping books without one", async () => {
    const html = await (await site.get("/")).text();

    expect(api.requests.some((request) => request.startsWith(CLASSICS))).toBe(true);
    expect(html).toContain(`src="${middlemarch.cover.medium}"`);
    expect(html).toContain('alt="Middlemarch by George Eliot"');
    expect(html).not.toContain("Stoner");
  });

  it("still renders without covers when the API fails", async () => {
    api.respondJson(CLASSICS, { status: 500, title: "Internal Server Error" }, 500);

    const response = await site.get("/");
    const html = await response.text();

    expect(response.status).toBe(200);
    expect(html).toContain("Know the page you’re on in every book.");
    expect(html).not.toContain("covers.usedogear.com");
  });

  it("still renders when the API does not answer in time", async () => {
    api.respond(CLASSICS, () => {});

    const started = Date.now();
    const response = await site.get("/");

    expect(response.status).toBe(200);
    expect(Date.now() - started).toBeLessThan(4_000);
  });
});

describe("the German landing page", () => {
  it("is served under /de/ in German with du", async () => {
    const response = await site.get("/de/", { "Accept-Language": "en" });
    const html = await response.text();

    expect(response.status).toBe(200);
    expect(html).toContain('<html lang="de"');
    expect(html).toContain("Das Eselsohr für alle deine Bücher.");
    expect(html).not.toMatch(/\b(Sie|Ihre?n?)\b/);
    expect(html).toContain('<link rel="canonical" href="https://usedogear.com/de/"');
    expect(html).toContain('<meta property="og:image" content="https://usedogear.com/og/landing-de.png"');
  });

  it("links to both stores and shows the covers with German alt text", async () => {
    const html = await (await site.get("/de/")).text();

    expect(html).toContain(`href="${APP_STORE_URL}"`);
    expect(html).toContain("Google Play");
    expect(html).toContain('alt="Middlemarch von George Eliot"');
  });
});

describe("the language redirect", () => {
  it("sends a browser that prefers German to /de/", async () => {
    const response = await site.get("/", { "Accept-Language": "de-AT,de;q=0.9,en;q=0.8" });

    expect(response.status).toBe(302);
    expect(response.headers.get("location")).toBe("/de/");
    expect(response.headers.get("vary")).toMatch(/Accept-Language/i);
  });

  it("keeps English when it outranks German", async () => {
    const response = await site.get("/", { "Accept-Language": "en-US,en;q=0.9,de;q=0.8" });

    expect(response.status).toBe(200);
  });

  it("keeps English for languages the site does not have", async () => {
    const response = await site.get("/", { "Accept-Language": "fr-FR,fr;q=0.9" });

    expect(response.status).toBe(200);
  });

  it("remembers a reader who switches to English", async () => {
    const switched = await site.get("/?lang=en", { "Accept-Language": "de" });
    const cookie = switched.headers.get("set-cookie") ?? "";

    expect(switched.status).toBe(302);
    expect(switched.headers.get("location")).toBe("/");
    expect(cookie).toMatch(/^lang=en;/);

    const home = await site.get("/", { "Accept-Language": "de", Cookie: "lang=en" });
    expect(home.status).toBe(200);
  });

  it("remembers a reader who switches to German", async () => {
    const switched = await site.get("/de/?lang=de", { "Accept-Language": "en" });

    expect(switched.status).toBe(302);
    expect(switched.headers.get("location")).toBe("/de/");
    expect(switched.headers.get("set-cookie")).toMatch(/^lang=de;/);

    const home = await site.get("/", { "Accept-Language": "en", Cookie: "lang=de" });
    expect(home.status).toBe(302);
    expect(home.headers.get("location")).toBe("/de/");
  });

  it("keeps the switch redirect on this site", async () => {
    const response = await site.get("//evil.example/?lang=en");

    expect(response.status).toBe(302);
    expect(response.headers.get("location")).toBe("/evil.example/");
  });

  it("does not redirect any page other than the landing page", async () => {
    const response = await site.get("/de/", { "Accept-Language": "en" });

    expect(response.status).toBe(200);
  });
});
