import { useMutation } from "@tanstack/react-query";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Button } from "../ui/Button";
import { Icon } from "../ui/Icon";
import { Notice } from "../ui/Notice";
import { Text } from "../ui/Text";
import { resendVerification } from "./account";
import { formText, problemFromError } from "./problems";

export function VerifyEmailBanner({ email }: { email: string }) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const sent = t("verifyBanner.sent", { email });
  const resend = useMutation({
    mutationFn: () => resendVerification(email),
    onSuccess: () => AccessibilityInfo.announceForAccessibility(sent),
  });
  const failure = resend.error ? formText(t, problemFromError(resend.error).form) : undefined;
  return (
    <Notice
      icon="mail"
      message={t("verifyBanner.body")}
      action={
        <View style={styles.action}>
          {resend.isSuccess ? (
            <View style={styles.status}>
              <Icon name="check" size="small" color={theme.colors.text.primary} />
              <Text variant="callout" style={styles.statusText}>
                {sent}
              </Text>
            </View>
          ) : (
            <Button
              kind="secondary"
              label={t("verifyBanner.resend")}
              busy={resend.isPending}
              onPress={() => resend.mutate()}
            />
          )}
          {failure ? (
            <View style={styles.status} accessibilityRole="alert">
              <Icon name="alert" size="small" color={theme.colors.text.error} />
              <Text variant="callout" style={styles.statusText}>
                {failure}
              </Text>
            </View>
          ) : null}
        </View>
      }
    />
  );
}

const styles = StyleSheet.create((theme) => ({
  action: {
    gap: theme.space.xs,
    paddingStart: theme.size.icon.small + theme.space.xs,
  },
  status: {
    flexDirection: "row",
    gap: theme.space.xs,
    alignItems: "flex-start",
  },
  statusText: {
    flex: 1,
  },
}));
