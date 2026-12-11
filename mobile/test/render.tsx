import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render } from "@testing-library/react-native";
import { ExpoRoot, Stack } from "expo-router";
import { getMockContext } from "expo-router/testing-library";
import { useState, type ReactNode } from "react";
import { SafeAreaProvider } from "react-native-safe-area-context";
import SearchRoute from "../src/app/(tabs)/search";
import AuthorRoute from "../src/app/author/[id]";
import BookRoute from "../src/app/book/[id]";
import GenreRoute from "../src/app/genre/[genre]";
import ScanRoute from "../src/app/scan";

const metrics = { frame: { x: 0, y: 0, width: 390, height: 844 }, insets: { top: 47, left: 0, right: 0, bottom: 34 } };

function Providers({ children }: { children?: ReactNode }) {
  const [client] = useState(
    () => new QueryClient({ defaultOptions: { queries: { retry: false, gcTime: Infinity } } }),
  );
  return (
    <SafeAreaProvider initialMetrics={metrics}>
      <QueryClientProvider client={client}>{children}</QueryClientProvider>
    </SafeAreaProvider>
  );
}

const routes = getMockContext({
  _layout: () => <Stack screenOptions={{ headerShown: false }} />,
  search: SearchRoute,
  "book/[id]": BookRoute,
  "author/[id]": AuthorRoute,
  "genre/[genre]": GenreRoute,
  scan: ScanRoute,
});

export function renderAt(initialUrl: string) {
  process.env.EXPO_ROUTER_IMPORT_MODE = "sync";
  return render(<ExpoRoot context={routes} location={initialUrl} wrapper={Providers} />);
}
