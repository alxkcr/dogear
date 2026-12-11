import { useMutation } from "@tanstack/react-query";
import type { TFunction } from "i18next";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, ActivityIndicator, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { resendVerification } from "../auth/account";
import { formText, problemFromError } from "../auth/problems";
import { Button } from "../ui/Button";
import { Icon } from "../ui/Icon";
import { Notice } from "../ui/Notice";
import { Text } from "../ui/Text";
import { useShowAfterDelay } from "../ui/useShowAfterDelay";
import type { ReviewProblem } from "./queries";

type Props = {
  purpose: "review" | "report";
  email: string;
  checking: boolean;
  onCheck: () => void;
};

export function VerifyEmailFirst({ purpose, email, checking, onCheck }: Props) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const sent = t("verifyBanner.sent", { email });
  const resend = useMutation({
    mutationFn: () => resendVerification(email),
    onSuccess: () => AccessibilityInfo.announceForAccessibility(sent),
  });
  const failure = resend.error ? formText(t, problemFromError(resend.error).form) : undefined;

  return (
    <View style={styles.content}>
      <Icon name="mail" color={theme.colors.text.primary} />
      <Text variant="title2" accessibilityRole="header">
        {t("reviews.verify.title")}
      </Text>
      <Text tone="secondary">{t(`reviews.verify.${purpose}`, { email })}</Text>
      {resend.isSuccess ? (
        <View style={styles.status}>
          <Icon name="check" size="small" color={theme.colors.text.primary} />
          <Text variant="callout" style={styles.statusText}>
            {sent}
          </Text>
        </View>
      ) : (
        <Button label={t("verifyBanner.resend")} busy={resend.isPending} onPress={() => resend.mutate()} />
      )}
      {failure ? <Notice tone="error" message={failure} /> : null}
      <Button kind="secondary" label={t("reviews.verify.check")} busy={checking} onPress={onCheck} />
    </View>
  );
}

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

const styles = StyleSheet.create((theme) => ({
  content: {
    gap: theme.space.sm,
    paddingVertical: theme.space.lg,
    alignItems: "flex-start",
  },
  status: {
    flexDirection: "row",
    gap: theme.space.xs,
    alignItems: "flex-start",
    minHeight: theme.size.control,
  },
  statusText: {
    flex: 1,
  },
}));
