import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useSyncExternalStore, type ReactNode } from "react";
import { session } from "./session";

export function useSessionStatus() {
  return useSyncExternalStore(session.subscribe, session.status);
}

export function SessionProvider({ children }: { children?: ReactNode }) {
  const queryClient = useQueryClient();

  useEffect(() => {
    let previous = session.status();
    const unsubscribe = session.subscribe(() => {
      const current = session.status();
      if (current !== previous) {
        queryClient.removeQueries({ queryKey: ["me"] });
      }
      previous = current;
    });
    session.restore();
    return unsubscribe;
  }, [queryClient]);

  return children;
}
