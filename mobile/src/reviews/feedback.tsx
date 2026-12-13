import type { TFunction } from "i18next";
import { ActivityIndicator } from "react-native";
import { useUnistyles } from "react-native-unistyles";
import { useShowAfterDelay } from "../ui/useShowAfterDelay";
import type { ReviewProblem } from "./queries";

export function Loading({ label }: { label: string }) {
  const { theme } = useUnistyles();
  const visible = useShowAfterDelay();
  return visible ? <ActivityIndicator color={theme.colors.text.secondary} accessibilityLabel={label} /> : null;
}

export function problemText(t: TFunction, problem: ReviewProblem) {
  switch (problem) {
    case "bookNotStarted":
      return t("reviews.editor.notStartedBody");
    case "alreadyReported":
      return t("reviews.reporting.alreadyReported");
    case "gone":
      return t("reviews.reporting.gone");
    case "offline":
      return t("auth.problem.offline");
    default:
      return t("auth.problem.unexpected");
  }
}
