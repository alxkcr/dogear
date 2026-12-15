import { afterEach, describe, expect, it } from "vitest";
import { startSite, type Site } from "./harness";

let site: Site | undefined;

afterEach(async () => {
  await site?.close();
  site = undefined;
});

describe("the Universal Links association file", () => {
  it("lets com.usedogear.app open verification, reset, book and profile links", async () => {
    site = await startSite({ APPLE_TEAM_ID: "A1B2C3D4E5" });

    const response = await site.get("/.well-known/apple-app-site-association");

    expect(response.status).toBe(200);
    expect(response.headers.get("content-type")).toBe("application/json");
    expect(await response.json()).toEqual({
      applinks: {
        details: [
          {
            appIDs: ["A1B2C3D4E5.com.usedogear.app"],
            components: [{ "/": "/verify-email" }, { "/": "/reset-password" }, { "/": "/books/*" }, { "/": "/u/*" }],
          },
        ],
      },
    });
  });

  it("shows a named placeholder until the team ID is configured", async () => {
    site = await startSite({ APPLE_TEAM_ID: "" });

    const association = await (await site.get("/.well-known/apple-app-site-association")).json();

    expect(association.applinks.details[0].appIDs).toEqual(["[APPLE_TEAM_ID].com.usedogear.app"]);
  });
});

describe("the App Links association file", () => {
  it("names com.usedogear.app with every configured signing certificate", async () => {
    site = await startSite({ ANDROID_SHA256_CERT_FINGERPRINTS: "AA:BB:CC, DD:EE:FF" });

    const response = await site.get("/.well-known/assetlinks.json");

    expect(response.status).toBe(200);
    expect(response.headers.get("content-type")).toBe("application/json");
    expect(await response.json()).toEqual([
      {
        relation: ["delegate_permission/common.handle_all_urls"],
        target: {
          namespace: "android_app",
          package_name: "com.usedogear.app",
          sha256_cert_fingerprints: ["AA:BB:CC", "DD:EE:FF"],
        },
      },
    ]);
  });

  it("shows a named placeholder until the fingerprints are configured", async () => {
    site = await startSite({ ANDROID_SHA256_CERT_FINGERPRINTS: "" });

    const links = await (await site.get("/.well-known/assetlinks.json")).json();

    expect(links[0].target.sha256_cert_fingerprints).toEqual(["[ANDROID_SHA256_CERT_FINGERPRINTS]"]);
  });
});
