import i18n from "../src/i18n";
import { clearSecureStore } from "./secureStore";
import { server } from "./server";

jest.mock("expo-secure-store", () => jest.requireActual("./secureStore"));

declare global {
  var nodeFetch: Pick<typeof globalThis, "fetch" | "Request" | "Response" | "Headers">;
}

for (const [name, value] of Object.entries(globalThis.nodeFetch)) {
  Object.defineProperty(globalThis, name, { value, writable: true, configurable: true });
}

beforeAll(() => server.listen({ onUnhandledFrame: "error" }));
beforeEach(() => {
  clearSecureStore();
  return i18n.changeLanguage("en");
});
afterEach(() => server.resetHandlers());
afterAll(() => server.close());
