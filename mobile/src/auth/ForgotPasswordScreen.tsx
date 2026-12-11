import { useMutation } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, ScrollView, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { Button } from "../ui/Button";
import { Notice } from "../ui/Notice";
import { Text } from "../ui/Text";
import { TextField } from "../ui/TextField";
import { requestPasswordReset } from "./account";
import { emailProblem, fieldText, formText, problemFromError } from "./problems";

export function ForgotPasswordScreen() {
  const { t } = useTranslation();
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [touched, setTouched] = useState(false);
  const send = useMutation({
    mutationFn: (address: string) => requestPasswordReset(address),
    onSuccess: (_, address) => AccessibilityInfo.announceForAccessibility(t("auth.reset.sent", { email: address })),
  });
  const problem = send.error ? problemFromError(send.error) : undefined;
  const trimmed = email.trim();
  const localError = emailProblem(trimmed);
  const formError = formText(t, problem?.form);

  const onSubmit = () => {
    setTouched(true);
    if (!localError) {
      send.mutate(trimmed);
    }
  };

  return (
    <ScrollView style={styles.screen} contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
      <View style={styles.intro}>
        <Text variant="title1" accessibilityRole="header">
          {t("auth.reset.title")}
        </Text>
        <Text tone="secondary">{t("auth.reset.body")}</Text>
      </View>
      {send.isSuccess ? (
        <Notice icon="check" message={t("auth.reset.sent", { email: send.variables })} />
      ) : (
        <TextField
          label={t("auth.email")}
          error={fieldText(t, (touched && localError) || problem?.fields.email)}
          value={email}
          onChangeText={(value) => {
            setEmail(value);
            send.reset();
          }}
          onBlur={() => setTouched(true)}
          autoCapitalize="none"
          autoCorrect={false}
          autoComplete="email"
          textContentType="username"
          keyboardType="email-address"
          returnKeyType="send"
          onSubmitEditing={onSubmit}
        />
      )}
      {formError ? <Notice tone="error" message={formError} /> : null}
      <View style={styles.actions}>
        {send.isSuccess ? null : (
          <Button label={t("auth.reset.send")} onPress={onSubmit} busy={send.isPending} stretch />
        )}
        <Button
          kind={send.isSuccess ? "secondary" : "plain"}
          label={t("auth.reset.backToLogIn")}
          onPress={() => router.back()}
        />
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create((theme, runtime) => ({
  screen: {
    flex: 1,
    backgroundColor: theme.colors.background.canvas,
  },
  content: {
    paddingTop: theme.space.lg,
    paddingHorizontal: theme.space.md,
    paddingBottom: runtime.insets.bottom + theme.space.xl,
    gap: theme.space.lg,
  },
  intro: {
    gap: theme.space.xs,
  },
  actions: {
    gap: theme.space.sm,
  },
}));
