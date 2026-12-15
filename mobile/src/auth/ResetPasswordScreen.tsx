import { useMutation } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, ScrollView, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { Button } from "../ui/Button";
import { Notice } from "../ui/Notice";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { TextField } from "../ui/TextField";
import { resetPassword } from "./account";
import { emailProblem, fieldText, formText, newPasswordProblem, problemFromError, type Field } from "./problems";

type ResetField = Extract<Field, "email" | "newPassword">;

export function ResetPasswordScreen({ token }: { token?: string }) {
  const { t } = useTranslation();
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [touched, setTouched] = useState<ReadonlySet<ResetField>>(new Set());
  const reset = useMutation({
    mutationFn: (input: { token: string; email: string; newPassword: string }) =>
      resetPassword(input.token, input.email, input.newPassword),
    onSuccess: (outcome) =>
      AccessibilityInfo.announceForAccessibility(
        t(outcome === "invalidLink" ? "resetPassword.invalid.title" : "resetPassword.saved.title"),
      ),
  });

  if (!token || reset.data === "invalidLink") {
    return <InvalidLink />;
  }
  if (reset.data) {
    return <Saved signedIn={reset.data === "signedIn"} />;
  }

  const problem = reset.error ? problemFromError(reset.error) : undefined;
  const formError = formText(t, problem?.form);
  const localErrors: Record<ResetField, Parameters<typeof fieldText>[1]> = {
    email: emailProblem(email.trim()),
    newPassword: newPasswordProblem(newPassword),
  };
  const errorFor = (field: ResetField) =>
    fieldText(t, (touched.has(field) && localErrors[field]) || problem?.fields[field]);
  const touch = (field: ResetField) => setTouched((current) => new Set(current).add(field));
  const edit = (setter: (value: string) => void) => (value: string) => {
    setter(value);
    reset.reset();
  };

  const onSubmit = () => {
    setTouched(new Set<ResetField>(["email", "newPassword"]));
    if (!localErrors.email && !localErrors.newPassword) {
      reset.mutate({ token, email: email.trim(), newPassword });
    }
  };

  return (
    <ScrollView style={styles.screen} contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
      <View style={styles.intro}>
        <Text variant="title1" accessibilityRole="header">
          {t("resetPassword.title")}
        </Text>
        <Text tone="secondary">{t("resetPassword.body")}</Text>
      </View>
      <View style={styles.fields}>
        <TextField
          label={t("auth.email")}
          error={errorFor("email")}
          value={email}
          onChangeText={edit(setEmail)}
          onBlur={() => touch("email")}
          autoCapitalize="none"
          autoCorrect={false}
          autoComplete="email"
          textContentType="username"
          keyboardType="email-address"
        />
        <TextField
          label={t("settings.newPassword")}
          hint={t("auth.passwordHint")}
          error={errorFor("newPassword")}
          value={newPassword}
          onChangeText={edit(setNewPassword)}
          onBlur={() => touch("newPassword")}
          secureTextEntry
          autoCapitalize="none"
          autoCorrect={false}
          autoComplete="new-password"
          textContentType="newPassword"
          returnKeyType="go"
          onSubmitEditing={onSubmit}
        />
      </View>
      {formError ? <Notice tone="error" message={formError} /> : null}
      <View style={styles.actions}>
        <Button label={t("resetPassword.save")} onPress={onSubmit} busy={reset.isPending} stretch />
        <Button kind="plain" label={t("auth.reset.backToLogIn")} onPress={() => router.replace("/sign-in")} />
      </View>
    </ScrollView>
  );
}

function Saved({ signedIn }: { signedIn: boolean }) {
  const { t } = useTranslation();
  const router = useRouter();
  return (
    <View style={styles.state}>
      <StateMessage
        title={t("resetPassword.saved.title")}
        body={t(signedIn ? "resetPassword.saved.signedIn" : "resetPassword.saved.changed")}
        action={
          signedIn ? (
            <Button label={t("common.openProfile")} onPress={() => router.replace("/profile")} />
          ) : (
            <Button label={t("auth.logIn")} onPress={() => router.replace("/sign-in")} />
          )
        }
      />
    </View>
  );
}

function InvalidLink() {
  const { t } = useTranslation();
  const router = useRouter();
  return (
    <View style={styles.state}>
      <StateMessage
        title={t("resetPassword.invalid.title")}
        body={t("resetPassword.invalid.body")}
        action={
          <Button label={t("resetPassword.invalid.action")} onPress={() => router.replace("/forgot-password")} />
        }
      />
    </View>
  );
}

const styles = StyleSheet.create((theme, runtime) => ({
  screen: {
    flex: 1,
    backgroundColor: theme.colors.background.canvas,
  },
  content: {
    paddingTop: runtime.insets.top + theme.space.lg,
    paddingHorizontal: theme.space.md,
    paddingBottom: runtime.insets.bottom + theme.space.xl,
    gap: theme.space.lg,
  },
  intro: {
    gap: theme.space.xs,
  },
  fields: {
    gap: theme.space.md,
  },
  actions: {
    gap: theme.space.sm,
  },
  state: {
    flex: 1,
    backgroundColor: theme.colors.background.canvas,
    paddingTop: runtime.insets.top + theme.space.lg,
    paddingBottom: runtime.insets.bottom + theme.space.lg,
    paddingHorizontal: theme.space.md,
  },
}));
