import { afterAll, beforeAll, describe, expect, it } from "vitest";
import { startFakeApi, startSite, type FakeApi, type Site } from "./harness";

const APP_STORE_URL = "https://apps.apple.com/app/dogear/id123";
const PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.usedogear.app";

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

function main(html: string) {
  return html.slice(html.indexOf("<main"), html.indexOf("</main>"));
}

describe("opening the reset link without the app", () => {
  it("explains how to finish in the app, with both stores, and uses nothing up", async () => {
    const response = await site.get("/reset-password?token=abc-123");
    const html = await response.text();

    expect(response.status).toBe(200);
    expect(html).toContain('<html lang="en"');
    expect(html).toMatch(/<h1[^>]*>Choose your new password in the app<\/h1>/);
    expect(main(html)).toContain("on the device where the Dogear app is installed");
    expect(main(html)).toContain(`href="${APP_STORE_URL}"`);
    expect(main(html)).toContain(`href="${PLAY_STORE_URL}"`);
    expect(main(html)).not.toContain("<form");
    expect(main(html)).not.toContain("abc-123");
    expect(api.requests).toEqual([]);
  });

  it("keeps the token out of caches, search engines and referrers", async () => {
    const response = await site.get("/reset-password?token=abc-123");
    const html = await response.text();

    expect(response.headers.get("cache-control")).toBe("no-store");
    expect(response.headers.get("referrer-policy")).toBe("no-referrer");
    expect(response.headers.get("x-robots-tag")).toBe("noindex");
    expect(html).toContain('<link rel="canonical" href="https://usedogear.com/reset-password"');
  });

  it("sends German readers to the German page and keeps the token private", async () => {
    const response = await site.get("/reset-password?token=abc-123", { "Accept-Language": "de-DE,de;q=0.9" });

    expect(response.status).toBe(302);
    expect(response.headers.get("location")).toBe("/de/reset-password?token=abc-123");
    expect(response.headers.get("cache-control")).toBe("no-store");
    expect(response.headers.get("referrer-policy")).toBe("no-referrer");
  });

  it("explains the next step in German with du", async () => {
    const response = await site.get("/de/reset-password?token=abc-123", { "Accept-Language": "en" });
    const html = await response.text();

    expect(response.status).toBe(200);
    expect(html).toContain('<html lang="de"');
    expect(html).toMatch(/<h1[^>]*>Neues Passwort in der App festlegen<\/h1>/);
    expect(main(html)).toContain(`href="${APP_STORE_URL}"`);
    expect(main(html)).toContain(`href="${PLAY_STORE_URL}"`);
    expect(main(html)).toMatch(/\b([Dd]u|dein(e[mnrs]?)?)\b/);
    expect(main(html)).not.toMatch(/\b(Sie|Ihre?)\b/);
  });
});
