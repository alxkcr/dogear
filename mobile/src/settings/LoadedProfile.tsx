import { Redirect } from "expo-router";
import type { ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { ActivityIndicator } from "react-native";
import { useUnistyles } from "react-native-unistyles";
import { useProfile, type Profile } from "../auth/account";
import { formText, problemFromError } from "../auth/problems";
import { useSessionStatus } from "../auth/SessionProvider";
import { Button } from "../ui/Button";
import { StateMessage } from "../ui/StateMessage";
import { useShowAfterDelay } from "../ui/useShowAfterDelay";
import { SettingsPage } from "./SettingsPage";

type Props = {
  title: string;
  children: (profile: Profile) => ReactNode;
};

export function LoadedProfile({ title, children }: Props) {
  const { t } = useTranslation();
  const status = useSessionStatus();
  const profile = useProfile();

  if (status === "signedOut") {
    return <Redirect href="/profile" />;
  }
  if (profile.data) {
    return children(profile.data);
  }
  return (
    <SettingsPage title={title}>
      {profile.isError ? (
        <StateMessage
          tone="error"
          title={t("account.error")}
          body={formText(t, problemFromError(profile.error).form) ?? t("auth.problem.unexpected")}
          action={<Button label={t("common.retry")} onPress={() => profile.refetch()} />}
        />
      ) : (
        <Loading />
      )}
    </SettingsPage>
  );
}

function Loading() {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const visible = useShowAfterDelay();
  return visible ? (
    <ActivityIndicator color={theme.colors.text.secondary} accessibilityLabel={t("account.loading")} />
  ) : null;
}
