import i18n from "../src/i18n";
import { server } from "./server";

declare global {
  var nodeFetch: Pick<typeof globalThis, "fetch" | "Request" | "Response" | "Headers">;
}

for (const [name, value] of Object.entries(globalThis.nodeFetch)) {
  Object.defineProperty(globalThis, name, { value, writable: true, configurable: true });
}

beforeAll(() => server.listen({ onUnhandledFrame: "error" }));
beforeEach(() => i18n.changeLanguage("en"));
afterEach(() => server.resetHandlers());
afterAll(() => server.close());
