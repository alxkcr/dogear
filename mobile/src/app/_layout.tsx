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
import { useUnistyles } from "react-native-unistyles";
import { SessionProvider } from "../auth/SessionProvider";
import { initCrashReporting, withCrashReporting } from "../sentry";

initCrashReporting();
SplashScreen.preventAutoHideAsync();

const fonts = {
  "Newsreader-500": Newsreader_500Medium,
  "Newsreader-600": Newsreader_600SemiBold,
  "AtkinsonHyperlegibleNext-400": AtkinsonHyperlegibleNext_400Regular,
  "AtkinsonHyperlegibleNext-600": AtkinsonHyperlegibleNext_600SemiBold,
};

const DETAIL_ROUTES = [
  "books/[id]",
  "u/[id]",
  "author/[id]",
  "genre/[genre]",
  "review/[bookId]",
  "report-review",
  "forgot-password",
  "scan",
  "edit-profile",
  "login-methods",
  "change-password",
  "delete-account",
  "licenses",
];

function RootLayout() {
  const [queryClient] = useState(() => new QueryClient());
  const [loaded, error] = useFonts(fonts);
  const { theme } = useUnistyles();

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
      <SessionProvider>
        <StatusBar style="auto" />
        <Stack screenOptions={{ headerShown: false }}>
          <Stack.Screen name="sign-in" options={{ presentation: "modal" }} />
          <Stack.Screen name="favorite-genres" options={{ presentation: "modal" }} />
          {DETAIL_ROUTES.map((name) => (
            <Stack.Screen
              key={name}
              name={name}
              options={{
                headerShown: true,
                title: "",
                headerBackButtonDisplayMode: "minimal",
                headerShadowVisible: false,
                headerStyle: {
                  backgroundColor: theme.colors.background.canvas,
                },
                headerTintColor: theme.colors.text.primary,
              }}
            />
          ))}
        </Stack>
      </SessionProvider>
    </QueryClientProvider>
  );
}

export default withCrashReporting(RootLayout);
