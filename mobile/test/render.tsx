import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render } from "@testing-library/react-native";
import { ExpoRoot, Stack } from "expo-router";
import { getMockContext } from "expo-router/testing-library";
import { useState, type ReactNode } from "react";
import { SafeAreaProvider } from "react-native-safe-area-context";
import DiscoverRoute from "../src/app/(tabs)/discover";
import ProfileRoute from "../src/app/(tabs)/profile";
import ReadingRoute from "../src/app/(tabs)/reading";
import SearchRoute from "../src/app/(tabs)/search";
import ShelfRoute from "../src/app/(tabs)/shelf";
import PublicProfileRoute from "../src/app/u/[id]";
import AuthorRoute from "../src/app/author/[id]";
import BookRoute from "../src/app/books/[id]";
import IndexRoute from "../src/app/index";
import FavoriteGenresRoute from "../src/app/favorite-genres";
import ChangePasswordRoute from "../src/app/change-password";
import DeleteAccountRoute from "../src/app/delete-account";
import EditProfileRoute from "../src/app/edit-profile";
import ForgotPasswordRoute from "../src/app/forgot-password";
import GenreRoute from "../src/app/genre/[genre]";
import LicensesRoute from "../src/app/licenses";
import ReportReviewRoute from "../src/app/report-review";
import ResetPasswordRoute from "../src/app/reset-password";
import ReviewRoute from "../src/app/review/[bookId]";
import ScanRoute from "../src/app/scan";
import SignInRoute from "../src/app/sign-in";
import LoginMethodsRoute from "../src/app/login-methods";
import VerifyEmailRoute from "../src/app/verify-email";
import { SessionProvider } from "../src/auth/SessionProvider";

const metrics = { frame: { x: 0, y: 0, width: 390, height: 844 }, insets: { top: 47, left: 0, right: 0, bottom: 34 } };

function Providers({ children }: { children?: ReactNode }) {
  const [client] = useState(
    () => new QueryClient({ defaultOptions: { queries: { retry: false, gcTime: Infinity } } }),
  );
  return (
    <SafeAreaProvider initialMetrics={metrics}>
      <QueryClientProvider client={client}>
        <SessionProvider>{children}</SessionProvider>
      </QueryClientProvider>
    </SafeAreaProvider>
  );
}

const routes = getMockContext({
  _layout: () => <Stack screenOptions={{ headerShown: false }} />,
  index: IndexRoute,
  reading: ReadingRoute,
  search: SearchRoute,
  "books/[id]": BookRoute,
  "u/[id]": PublicProfileRoute,
  "author/[id]": AuthorRoute,
  "genre/[genre]": GenreRoute,
  scan: ScanRoute,
  "review/[bookId]": ReviewRoute,
  "report-review": ReportReviewRoute,
  profile: ProfileRoute,
  shelf: ShelfRoute,
  "sign-in": SignInRoute,
  "forgot-password": ForgotPasswordRoute,
  discover: DiscoverRoute,
  "favorite-genres": FavoriteGenresRoute,
  "edit-profile": EditProfileRoute,
  "login-methods": LoginMethodsRoute,
  "change-password": ChangePasswordRoute,
  "delete-account": DeleteAccountRoute,
  licenses: LicensesRoute,
  "verify-email": VerifyEmailRoute,
  "reset-password": ResetPasswordRoute,
});

export function renderAt(initialUrl: string) {
  process.env.EXPO_ROUTER_IMPORT_MODE = "sync";
  return render(<ExpoRoot context={routes} location={initialUrl} wrapper={Providers} />);
}
