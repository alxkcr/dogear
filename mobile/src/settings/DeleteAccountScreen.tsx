import { useMutation } from "@tanstack/react-query";
import { Redirect, useRouter } from "expo-router";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { deleteAccount, useProfile } from "../auth/account";
import { formText, problemFromError } from "../auth/problems";
import { useSessionStatus } from "../auth/SessionProvider";
import { Button } from "../ui/Button";
import { Notice } from "../ui/Notice";
import { Text } from "../ui/Text";
import { SettingsPage } from "./SettingsPage";

export function DeleteAccountScreen() {
  const { t } = useTranslation();
  const router = useRouter();
  const status = useSessionStatus();
  const profile = useProfile();
  const remove = useMutation({
    mutationFn: deleteAccount,
    onSuccess: () => AccessibilityInfo.announceForAccessibility(t("settings.deletedTitle")),
  });
  const failure = remove.error ? formText(t, problemFromError(remove.error).form) : undefined;

  if (remove.isSuccess) {
    return (
      <SettingsPage title={t("settings.deletedTitle")} body={t("settings.deletedBody")}>
        <Button label={t("common.searchBooks")} onPress={() => router.dismissTo("/search")} />
      </SettingsPage>
    );
  }

  if (status === "signedOut" && remove.isIdle) {
    return <Redirect href="/profile" />;
  }

  return (
    <SettingsPage title={t("settings.deleteTitle")} body={t("settings.deleteBody")}>
      {profile.data?.email ? <Text>{t("settings.deleteLoggedInAs", { email: profile.data.email })}</Text> : null}
      {failure ? <Notice tone="error" message={failure} /> : null}
      <View style={styles.actions}>
        <Button
          kind="danger"
          label={t("settings.deleteAccount")}
          onPress={() => remove.mutate()}
          busy={remove.isPending}
          stretch
        />
        <Button kind="secondary" label={t("settings.keepAccount")} onPress={() => router.back()} stretch />
      </View>
    </SettingsPage>
  );
}

const styles = StyleSheet.create((theme) => ({
  actions: {
    gap: theme.space.sm,
  },
}));
