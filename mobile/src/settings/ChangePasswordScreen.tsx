import { useMutation } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { changePassword } from "../auth/account";
import { fieldText, formText, problemFromError, type Field } from "../auth/problems";
import { Button } from "../ui/Button";
import { Notice } from "../ui/Notice";
import { TextField } from "../ui/TextField";
import { LoadedProfile } from "./LoadedProfile";
import { SettingsPage } from "./SettingsPage";

type PasswordField = Extract<Field, "currentPassword" | "newPassword">;

const MIN_PASSWORD_LENGTH = 12;

export function ChangePasswordScreen() {
  const { t } = useTranslation();
  return (
    <LoadedProfile title={t("settings.changePassword")}>
      {(profile) => <Form email={profile.email ?? ""} />}
    </LoadedProfile>
  );
}

function Form({ email }: { email: string }) {
  const { t } = useTranslation();
  const router = useRouter();
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [touched, setTouched] = useState<ReadonlySet<PasswordField>>(new Set());
  const change = useMutation({
    mutationFn: () => changePassword(email, currentPassword, newPassword),
    onSuccess: () => AccessibilityInfo.announceForAccessibility(t("settings.passwordChanged")),
  });
  const problem = change.error ? problemFromError(change.error) : undefined;
  const formError = formText(t, problem?.form);

  const localErrors: Partial<Record<PasswordField, Parameters<typeof fieldText>[1]>> = {
    currentPassword: currentPassword ? undefined : "currentPasswordRequired",
    newPassword: [...newPassword].length < MIN_PASSWORD_LENGTH ? "passwordTooShort" : undefined,
  };
  const errorFor = (field: PasswordField) =>
    fieldText(t, (touched.has(field) && localErrors[field]) || problem?.fields[field]);
  const touch = (field: PasswordField) => setTouched((current) => new Set(current).add(field));
  const edit = (setter: (value: string) => void) => (value: string) => {
    setter(value);
    change.reset();
  };

  const onSubmit = () => {
    setTouched(new Set<PasswordField>(["currentPassword", "newPassword"]));
    if (!localErrors.currentPassword && !localErrors.newPassword) {
      change.mutate();
    }
  };

  if (change.isSuccess) {
    return (
      <SettingsPage title={t("settings.changePassword")}>
        <Notice icon="check" message={t("settings.passwordChanged")} />
        <Button kind="secondary" label={t("settings.backToProfile")} onPress={() => router.back()} />
      </SettingsPage>
    );
  }

  return (
    <SettingsPage title={t("settings.changePassword")}>
      <View style={styles.fields}>
        <TextField
          label={t("settings.currentPassword")}
          error={errorFor("currentPassword")}
          value={currentPassword}
          onChangeText={edit(setCurrentPassword)}
          onBlur={() => touch("currentPassword")}
          secureTextEntry
          autoCapitalize="none"
          autoCorrect={false}
          autoComplete="current-password"
          textContentType="password"
          returnKeyType="next"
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
      <Button label={t("settings.changePassword")} onPress={onSubmit} busy={change.isPending} stretch />
    </SettingsPage>
  );
}

const styles = StyleSheet.create((theme) => ({
  fields: {
    gap: theme.space.md,
  },
}));
