import type { IncomingMessage } from "node:http";
import { afterAll, beforeAll, beforeEach, describe, expect, it } from "vitest";
import { startFakeApi, startSite, type FakeApi, type Site } from "./harness";

const VERIFY = "/api/v1/auth/verify-email";

let api: FakeApi;
let site: Site;
let redeemed: { method: string | undefined; body: unknown }[];

beforeAll(async () => {
  api = await startFakeApi();
  site = await startSite({ DOGEAR_API_URL: api.url });
});

beforeEach(() => {
  api.reset();
  redeemed = [];
});

afterAll(async () => {
  await site?.close();
  await api?.close();
});

function apiAnswers(status: number, body: unknown) {
  api.respond(VERIFY, async (request, response) => {
    redeemed.push({ method: request.method, body: await json(request) });
    response.writeHead(status, { "Content-Type": status < 400 ? "application/json" : "application/problem+json" });
    response.end(JSON.stringify(body));
  });
}

function apiVerifies() {
  apiAnswers(200, { message: "Your email address is verified." });
}

function apiRejectsTheLink() {
  apiAnswers(400, {
    type: "https://api.usedogear.com/problems/invalid-verification-link",
    title: "Invalid verification link",
    status: 400,
  });
}

async function json(request: IncomingMessage) {
  let text = "";
  for await (const chunk of request) {
    text += chunk;
  }
  return text ? JSON.parse(text) : undefined;
}

function main(html: string) {
  return html.slice(html.indexOf("<main"), html.indexOf("</main>"));
}

describe("opening the verification link without the app", () => {
  it("asks for one click and uses nothing up", async () => {
    apiVerifies();

    const response = await site.get("/verify-email?token=abc-123");
    const html = await response.text();

    expect(response.status).toBe(200);
    expect(html).toContain('<html lang="en"');
    expect(html).toMatch(/<h1[^>]*>Confirm your email<\/h1>/);
    expect(main(html)).toMatch(/<form[^>]*method="post"/);
    expect(main(html)).toMatch(/<input[^>]*type="hidden"[^>]*name="token"[^>]*value="abc-123"/);
    expect(main(html)).toMatch(/<button[^>]*>Confirm email<\/button>/);
    expect(api.requests).toEqual([]);
  });

  it("keeps the token out of caches, search engines and referrers", async () => {
    const response = await site.get("/verify-email?token=abc-123");
    const html = await response.text();

    expect(response.headers.get("cache-control")).toBe("no-store");
    expect(response.headers.get("referrer-policy")).toBe("no-referrer");
    expect(response.headers.get("x-robots-tag")).toBe("noindex");
    expect(html).toContain('<link rel="canonical" href="https://usedogear.com/verify-email"');
  });

  it("keeps the token when the reader switches language", async () => {
    const html = await (await site.get("/verify-email?token=abc-123")).text();

    expect(html).toContain('href="/de/verify-email?token=abc-123&amp;lang=de"');
  });

  it("sends German readers to the German page with the token, still without verifying", async () => {
    apiVerifies();

    const response = await site.get("/verify-email?token=abc-123", { "Accept-Language": "de-DE,de;q=0.9,en;q=0.5" });

    expect(response.status).toBe(302);
    expect(response.headers.get("location")).toBe("/de/verify-email?token=abc-123");
    expect(response.headers.get("cache-control")).toBe("no-store");
    expect(response.headers.get("referrer-policy")).toBe("no-referrer");
    expect(api.requests).toEqual([]);
  });

  it("stays English for a reader who chose English", async () => {
    const response = await site.get("/verify-email?token=abc-123", { "Accept-Language": "de", Cookie: "lang=en" });

    expect(response.status).toBe(200);
  });

  it("says the link does not work when the token is missing", async () => {
    const response = await site.get("/verify-email");
    const html = await response.text();

    expect(response.status).toBe(400);
    expect(html).toMatch(/<h1[^>]*>This link doesn’t work<\/h1>/);
    expect(main(html)).not.toContain("<form");
  });
});

describe("confirming on the website", () => {
  it("posts the token to the API and shows that the email is confirmed", async () => {
    apiVerifies();

    const response = await site.submit("/verify-email", { token: "abc-123" });

    expect(redeemed).toEqual([{ method: "POST", body: { token: "abc-123" } }]);
    expect(response.status).toBe(303);
    expect(response.headers.get("location")).toBe("/verify-email?confirmed");

    const confirmed = await site.get("/verify-email?confirmed");
    const html = await confirmed.text();
    expect(confirmed.status).toBe(200);
    expect(html).toMatch(/<h1[^>]*>Email confirmed<\/h1>/);
    expect(main(html)).not.toContain("<form");
  });

  it("explains an expired or used link and where to get a new one", async () => {
    apiRejectsTheLink();

    const response = await site.submit("/verify-email", { token: "used" });
    const html = await response.text();

    expect(response.status).toBe(400);
    expect(html).toMatch(/<h1[^>]*>This link doesn’t work<\/h1>/);
    expect(main(html)).toContain("It has expired, was already used or is incomplete.");
    expect(main(html)).toContain("“Resend email”");
    expect(main(html)).not.toContain("<form");
  });

  it("offers another try with the same token when the API is down", async () => {
    apiAnswers(500, { status: 500, title: "Internal Server Error" });

    const response = await site.submit("/verify-email", { token: "abc-123" });
    const html = await response.text();

    expect(response.status).toBe(503);
    expect(html).toMatch(/<h1[^>]*>Couldn’t confirm your email<\/h1>/);
    expect(main(html)).toMatch(/<input[^>]*type="hidden"[^>]*name="token"[^>]*value="abc-123"/);
    expect(main(html)).toMatch(/<button[^>]*>Try again<\/button>/);
  });

  it("accepts the form on usedogear.com behind the TLS proxy", async () => {
    apiVerifies();

    const response = await site.submitBehindProxy("https://usedogear.com", "/verify-email", { token: "abc-123" });

    expect(response.status).toBe(303);
    expect(redeemed).toEqual([{ method: "POST", body: { token: "abc-123" } }]);
  });

  it("treats a post that is not the form as a link that does not work", async () => {
    apiVerifies();

    const response = await site.post("/verify-email", "application/json", '{"token":"abc-123"}');

    expect(response.status).toBe(400);
    expect(await response.text()).toMatch(/<h1[^>]*>This link doesn’t work<\/h1>/);
    expect(redeemed).toEqual([]);
  });

  it("refuses a form posted from another site", async () => {
    apiVerifies();

    const response = await site.submit("/verify-email", { token: "abc-123" }, "https://elsewhere.example");

    expect(response.status).toBe(403);
    expect(redeemed).toEqual([]);
  });
});

describe("the German verification page", () => {
  it("asks for the click in German with du", async () => {
    const response = await site.get("/de/verify-email?token=abc-123", { "Accept-Language": "en" });
    const html = await response.text();

    expect(response.status).toBe(200);
    expect(html).toContain('<html lang="de"');
    expect(html).toMatch(/<h1[^>]*>E-Mail bestätigen<\/h1>/);
    expect(main(html)).toMatch(/<button[^>]*>E-Mail bestätigen<\/button>/);
    expect(main(html)).toMatch(/\b(du|deine[sr]?)\b/);
    expect(main(html)).not.toMatch(/\b(Sie|Ihre?)\b/);
  });

  it("confirms and stays German", async () => {
    apiVerifies();

    const response = await site.submit("/de/verify-email", { token: "abc-123" });

    expect(response.headers.get("location")).toBe("/de/verify-email?confirmed");
    const html = await (await site.get("/de/verify-email?confirmed")).text();
    expect(html).toMatch(/<h1[^>]*>E-Mail-Adresse bestätigt<\/h1>/);
  });

  it("explains a link that does not work, with the app’s own button name", async () => {
    apiRejectsTheLink();

    const html = await (await site.submit("/de/verify-email", { token: "used" })).text();

    expect(html).toMatch(/<h1[^>]*>Dieser Link funktioniert nicht<\/h1>/);
    expect(main(html)).toContain("„E-Mail erneut senden“");
  });
});
