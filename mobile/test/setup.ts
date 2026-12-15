import i18n from "../src/i18n";
import { appleAccount } from "./appleAuthentication";
import { googleAccount } from "./googleSignIn";
import { clearSecureStore } from "./secureStore";
import { server } from "./server";

jest.mock("expo-secure-store", () => jest.requireActual("./secureStore"));
jest.mock("@react-native-google-signin/google-signin", () => jest.requireActual("./googleSignIn"));
jest.mock("expo-apple-authentication", () => jest.requireActual("./appleAuthentication"));
jest.mock("expo-crypto", () => jest.requireActual("./crypto"));

declare global {
  var nodeFetch: Pick<typeof globalThis, "fetch" | "Request" | "Response" | "Headers">;
}

for (const [name, value] of Object.entries(globalThis.nodeFetch)) {
  Object.defineProperty(globalThis, name, { value, writable: true, configurable: true });
}

beforeAll(() => server.listen({ onUnhandledFrame: "error" }));
beforeEach(() => {
  clearSecureStore();
  googleAccount.reset();
  appleAccount.reset();
  return i18n.changeLanguage("en");
});
afterEach(() => server.resetHandlers());
afterAll(() => server.close());
