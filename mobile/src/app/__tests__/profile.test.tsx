import { act, fireEvent, render, screen } from "@testing-library/react-native";
import { Linking } from "react-native";
import i18n from "../../i18n";
import ProfileTab from "../(tabs)/profile";

describe("the Profile tab", () => {
  beforeEach(() => {
    jest.spyOn(Linking, "openURL").mockResolvedValue(undefined);
  });

  afterEach(() => {
    jest.clearAllMocks();
  });

  it("opens the legal notice and privacy policy on the website", async () => {
    await render(<ProfileTab />);

    await fireEvent.press(screen.getByRole("link", { name: "Legal notice" }));
    await fireEvent.press(screen.getByRole("link", { name: "Privacy policy" }));

    expect(Linking.openURL).toHaveBeenNthCalledWith(1, "https://usedogear.com/impressum");
    expect(Linking.openURL).toHaveBeenNthCalledWith(2, "https://usedogear.com/privacy");
  });

  it("opens the German pages in German", async () => {
    await act(() => i18n.changeLanguage("de"));
    await render(<ProfileTab />);

    await fireEvent.press(screen.getByRole("link", { name: "Impressum" }));
    await fireEvent.press(screen.getByRole("link", { name: "Datenschutzerklärung" }));

    expect(Linking.openURL).toHaveBeenNthCalledWith(1, "https://usedogear.com/de/impressum");
    expect(Linking.openURL).toHaveBeenNthCalledWith(2, "https://usedogear.com/de/privacy");
  });
});
