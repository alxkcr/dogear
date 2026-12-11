import "../i18n";
import { AtkinsonHyperlegibleNext_400Regular } from "@expo-google-fonts/atkinson-hyperlegible-next/400Regular";
import { AtkinsonHyperlegibleNext_600SemiBold } from "@expo-google-fonts/atkinson-hyperlegible-next/600SemiBold";
import { Newsreader_500Medium } from "@expo-google-fonts/newsreader/500Medium";
import { Newsreader_600SemiBold } from "@expo-google-fonts/newsreader/600SemiBold";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { useFonts } from "expo-font";
import { Stack } from "expo-router";
import * as SplashScreen from "expo-splash-screen";
import { StatusBar } from "expo-status-bar";
import { useEffect, useState } from "react";
import { initCrashReporting, withCrashReporting } from "../sentry";

initCrashReporting();
SplashScreen.preventAutoHideAsync();

const fonts = {
  "Newsreader-500": Newsreader_500Medium,
  "Newsreader-600": Newsreader_600SemiBold,
  "AtkinsonHyperlegibleNext-400": AtkinsonHyperlegibleNext_400Regular,
  "AtkinsonHyperlegibleNext-600": AtkinsonHyperlegibleNext_600SemiBold,
};

function RootLayout() {
  const [queryClient] = useState(() => new QueryClient());
  const [loaded, error] = useFonts(fonts);

  useEffect(() => {
    if (loaded || error) {
      SplashScreen.hideAsync();
    }
  }, [loaded, error]);

  if (!loaded && !error) {
    return null;
  }

  return (
    <QueryClientProvider client={queryClient}>
      <StatusBar style="auto" />
      <Stack screenOptions={{ headerShown: false }} />
    </QueryClientProvider>
  );
}

export default withCrashReporting(RootLayout);
