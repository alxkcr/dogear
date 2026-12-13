import { useMutation } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { resendVerification } from "../auth/account";
import { formText, problemFromError } from "../auth/problems";
import { Button } from "../ui/Button";
import { Icon } from "../ui/Icon";
import { Notice } from "../ui/Notice";
import { Text } from "../ui/Text";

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
  const [asked, setAsked] = useState(false);
  const stillUnconfirmed = asked && !checking;
  const unconfirmed = t("reviews.verify.unconfirmed");
  useEffect(() => {
    if (stillUnconfirmed) {
      AccessibilityInfo.announceForAccessibility(unconfirmed);
    }
  }, [stillUnconfirmed, unconfirmed]);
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
      {stillUnconfirmed ? <Notice message={unconfirmed} /> : null}
      <Button
        kind="secondary"
        label={t("reviews.verify.check")}
        busy={checking}
        onPress={() => {
          setAsked(true);
          onCheck();
        }}
      />
    </View>
  );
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
