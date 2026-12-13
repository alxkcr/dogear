import { useLocalSearchParams } from "expo-router";
import { SignInScreen } from "../auth/SignInScreen";
import type { SignInReason } from "../auth/useRequireSignIn";

const REASONS: readonly string[] = ["shelve", "track", "review", "report"] satisfies SignInReason[];

export default function SignInRoute() {
  const { mode, reason, title } = useLocalSearchParams<{ mode?: string; reason?: string; title?: string }>();
  return (
    <SignInScreen
      mode={mode === "signUp" ? "signUp" : "logIn"}
      reason={reason && REASONS.includes(reason) ? (reason as SignInReason) : undefined}
      title={title}
    />
  );
}
