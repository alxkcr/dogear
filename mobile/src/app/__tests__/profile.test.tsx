import { act, fireEvent, screen } from "@testing-library/react-native";
import { http, HttpResponse } from "msw";
import { Linking } from "react-native";
import i18n from "../../i18n";
import { renderAt } from "../../../test/render";
import { setItemAsync } from "../../../test/secureStore";
import { server } from "../../../test/server";

const API = "http://api.test/api/v1";
const tokens = { accessToken: "access-1", refreshToken: "refresh-1", tokenType: "Bearer", expiresIn: 900 };

describe("the Profile tab", () => {
  beforeEach(() => {
    jest.spyOn(Linking, "openURL").mockResolvedValue(undefined);
  });

  afterEach(() => {
    jest.clearAllMocks();
  });

  it("opens the legal notice and privacy policy on the website for guests", async () => {
    await renderAt("/profile");

    await fireEvent.press(await screen.findByRole("link", { name: "Legal notice" }));
    await fireEvent.press(screen.getByRole("link", { name: "Privacy policy" }));

    expect(Linking.openURL).toHaveBeenNthCalledWith(1, "https://usedogear.com/impressum");
    expect(Linking.openURL).toHaveBeenNthCalledWith(2, "https://usedogear.com/privacy");
  });

  it("keeps the legal links once signed in", async () => {
    server.use(
      http.get(`${API}/me`, () =>
        HttpResponse.json({ displayName: "Ada", email: "ada@example.com", emailVerified: true, favoriteGenres: [] }),
      ),
    );
    await setItemAsync("dogear.session", JSON.stringify(tokens));
    await renderAt("/profile");

    expect(await screen.findByText("ada@example.com")).toBeOnTheScreen();
    await fireEvent.press(screen.getByRole("link", { name: "Privacy policy" }));

    expect(Linking.openURL).toHaveBeenCalledWith("https://usedogear.com/privacy");
  });

  it("opens the German pages in German", async () => {
    await act(() => i18n.changeLanguage("de"));
    await renderAt("/profile");

    await fireEvent.press(await screen.findByRole("link", { name: "Impressum" }));
    await fireEvent.press(screen.getByRole("link", { name: "Datenschutzerklärung" }));

    expect(Linking.openURL).toHaveBeenNthCalledWith(1, "https://usedogear.com/de/impressum");
    expect(Linking.openURL).toHaveBeenNthCalledWith(2, "https://usedogear.com/de/privacy");
  });
});
