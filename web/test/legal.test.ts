import { afterAll, beforeAll, describe, expect, it } from "vitest";
import { startFakeApi, startSite, type FakeApi, type Site } from "./harness";

let api: FakeApi;
let site: Site;

beforeAll(async () => {
  api = await startFakeApi();
  site = await startSite({
    DOGEAR_API_URL: api.url,
    OPERATOR_NAME: "Erika Mustermann",
    OPERATOR_STREET: "Heidestraße 17",
    OPERATOR_POSTAL_CODE: "51147",
    OPERATOR_CITY: "Köln",
    OPERATOR_COUNTRY: "DE",
    OPERATOR_PHONE: "",
  });
});

afterAll(async () => {
  await site?.close();
  await api?.close();
});

describe("the privacy policy", () => {
  it("is served in English at /privacy with a German alternate", async () => {
    const response = await site.get("/privacy", { "Accept-Language": "de" });
    const html = await response.text();

    expect(response.status).toBe(200);
    expect(html).toContain('<html lang="en"');
    expect(html).toMatch(/<h1[^>]*>Privacy policy<\/h1>/);
    expect(html).toContain('<link rel="canonical" href="https://usedogear.com/privacy"');
    expect(html).toContain('<link rel="alternate" hreflang="de" href="https://usedogear.com/de/privacy"');
  });
});

describe("the German privacy policy", () => {
  it("is served at /de/privacy in German, addressing the reader with Sie", async () => {
    const response = await site.get("/de/privacy", { "Accept-Language": "en" });
    const html = await response.text();

    expect(response.status).toBe(200);
    expect(html).toContain('<html lang="de"');
    expect(html).toMatch(/<h1[^>]*>Datenschutzerklärung<\/h1>/);
    const main = html.slice(html.indexOf("<main"), html.indexOf("</main>"));
    expect(main).toMatch(/\bIhre?\b/);
    expect(main).not.toMatch(/\b(du|dein|deine|deinen|dir|dich)\b/);
    expect(html).toContain('<link rel="canonical" href="https://usedogear.com/de/privacy"');
  });

  it("names the controller and every service that processes data", async () => {
    const html = await (await site.get("/de/privacy")).text();

    expect(html).toContain("Erika Mustermann");
    expect(html).not.toMatch(/usedogear\.com[a-zäöü]/);
    ["Google", "Apple", "Sentry", "Hetzner", "Cloudflare", "Open Library", "Art. 77 DSGVO"].forEach((name) =>
      expect(html).toContain(name),
    );
  });
});

describe("the Impressum", () => {
  it("shows the operator's address and contact in German at /de/impressum", async () => {
    const html = await (await site.get("/de/impressum")).text();

    expect(html).toMatch(/<h1[^>]*>Impressum<\/h1>/);
    expect(html).toContain("Angaben gemäß § 5 DDG");
    expect(html).toContain("Heidestraße 17");
    expect(html).toContain("51147 Köln");
    expect(html).toContain("Deutschland");
    expect(html).toContain('href="mailto:dogear@usedogear.com"');
    expect(html).not.toContain("Telefon");
  });

  it("names the country in English at /impressum and points to the binding German version", async () => {
    const html = await (await site.get("/impressum")).text();

    expect(html).toContain('<html lang="en"');
    expect(html).toContain("Germany");
    expect(html).toContain('href="/de/impressum"');
  });
});

describe("links to the legal pages", () => {
  it("are in the footer of every page, in the page's language", async () => {
    const english = await (await site.get("/privacy")).text();
    const german = await (await site.get("/de/impressum")).text();

    expect(english).toMatch(/<a href="\/impressum"[^>]*>Legal notice<\/a>/);
    expect(english).toMatch(/<a href="\/privacy"[^>]*>Privacy policy<\/a>/);
    expect(german).toMatch(/<a href="\/de\/impressum"[^>]*>Impressum<\/a>/);
    expect(german).toMatch(/<a href="\/de\/privacy"[^>]*>Datenschutzerklärung<\/a>/);
  });

  it("switch language to the same legal page", async () => {
    const html = await (await site.get("/privacy")).text();

    expect(html).toContain('href="/de/privacy?lang=de"');
  });
});

describe("the legal texts", () => {
  it.each(["/impressum", "/privacy", "/de/impressum", "/de/privacy"])(
    "keep the space before inline links on %s",
    async (path) => {
      const html = await (await site.get(path)).text();

      expect(html).not.toMatch(/\p{L}<a /u);
    },
  );
});
