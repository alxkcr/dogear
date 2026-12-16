import { screen } from "@testing-library/react-native";
import { renderRouter } from "expo-router/testing-library";
import { SafeAreaProvider } from "react-native-safe-area-context";

const metrics = { frame: { x: 0, y: 0, width: 390, height: 844 }, insets: { top: 47, left: 0, right: 0, bottom: 34 } };

describe("app navigation", () => {
  it("lands a guest on Home with all four tabs", async () => {
    await renderRouter("./src/app", {
      initialUrl: "/",
      wrapper: ({ children }) => <SafeAreaProvider initialMetrics={metrics}>{children}</SafeAreaProvider>,
    });

    expect(await screen.findByRole("header", { name: "Home" })).toBeOnTheScreen();
    expect(screen).toHavePathname("/home");
    ["Home", "Search", "Shelf", "Profile"].forEach((tab, index) => {
      expect(screen.getByRole("button", { name: `${tab}, tab, ${index + 1} of 4` })).toBeOnTheScreen();
    });
  });
});
