import { resolveApiUrl } from "../config";

describe("resolveApiUrl", () => {
  it("uses the local stack in development and production otherwise", () => {
    expect(resolveApiUrl(undefined, true, "ios")).toBe("http://localhost:8080");
    expect(resolveApiUrl(undefined, false, "ios")).toBe("https://api.usedogear.com");
  });

  it("reaches the host machine from the Android emulator", () => {
    expect(resolveApiUrl(undefined, true, "android")).toBe("http://10.0.2.2:8080");
    expect(resolveApiUrl("http://127.0.0.1:9000/", true, "android")).toBe("http://10.0.2.2:9000/");
  });

  it("leaves other configured hosts alone", () => {
    expect(resolveApiUrl("http://192.168.1.20:8080", true, "android")).toBe("http://192.168.1.20:8080");
    expect(resolveApiUrl("https://localhost.example.com", true, "android")).toBe("https://localhost.example.com");
  });
});
