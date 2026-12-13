import { useRouter } from "expo-router";
import { useCallback } from "react";
import { session } from "./session";

export type SignInReason = "shelve" | "track" | "review" | "report";

let pendingAction: (() => void) | null = null;

export function takePendingAction() {
  const action = pendingAction;
  pendingAction = null;
  return action;
}

export function dropPendingAction() {
  pendingAction = null;
}

export function useRequireSignIn() {
  const router = useRouter();
  return useCallback(
    async (reason: SignInReason, title: string, action: () => void) => {
      await session.restored();
      if (session.status() === "signedIn") {
        action();
        return;
      }
      pendingAction = action;
      router.push({ pathname: "/sign-in", params: { reason, title } });
    },
    [router],
  );
}
