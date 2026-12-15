import { useTranslation } from "react-i18next";
import { ActivityIndicator, ScrollView, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Button } from "../ui/Button";
import { About } from "../settings/About";
import { PublicProfileSwitch } from "../settings/PublicProfileSwitch";
import { SettingsRow } from "../settings/SettingsRow";
import { Screen } from "../ui/Screen";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { useShowAfterDelay } from "../ui/useShowAfterDelay";
import { useProfile } from "./account";
import { formText, problemFromError } from "./problems";
import { session } from "./session";
import { useSessionStatus } from "./SessionProvider";
import { SignInInvite } from "./SignInInvite";
import { VerifyEmailBanner } from "./VerifyEmailBanner";

export function ProfileScreen() {
  const status = useSessionStatus();
  if (status === "signedOut") {
    return <SignInInvite tab="profile" footer={<About />} />;
  }
  return <Account />;
}

function Account() {
  const { t } = useTranslation();
  const profile = useProfile();
  const logOut = <Button kind="secondary" label={t("account.logOut")} onPress={() => session.signOut()} />;
  const deleteAccount = <SettingsRow tone="error" label={t("settings.deleteAccount")} href="/delete-account" />;

  if (profile.isError) {
    return (
      <Screen title={t("tabs.profile")}>
        <StateMessage
          tone="error"
          title={t("account.error")}
          body={formText(t, problemFromError(profile.error).form) ?? t("auth.problem.unexpected")}
          action={
            <View style={styles.actions}>
              <Button label={t("common.retry")} onPress={() => profile.refetch()} />
              {logOut}
            </View>
          }
        />
        {deleteAccount}
        <About />
      </Screen>
    );
  }

  const { data } = profile;
  return (
    <Screen title={t("tabs.profile")}>
      <ScrollView contentContainerStyle={styles.content}>
        {data ? (
          <>
            {data.emailVerified === false && data.email ? <VerifyEmailBanner email={data.email} /> : null}
            <View style={styles.identity}>
              <Text variant="title2" accessibilityRole="header">{data.displayName}</Text>
              <Text tone="secondary">{data.email}</Text>
            </View>
            <View>
              <SettingsRow label={t("settings.editProfile")} href="/edit-profile" />
              <SettingsRow label={t("settings.loginMethods")} href="/login-methods" />
              <SettingsRow label={t("settings.changePassword")} href="/change-password" />
            </View>
            <PublicProfileSwitch profile={data} />
            {data.visibility === "PUBLIC" && data.id ? (
              <SettingsRow label={t("publicProfile.view")} href={`/u/${data.id}`} />
            ) : null}
            {logOut}
            {deleteAccount}
          </>
        ) : (
          <Loading />
        )}
        <View style={styles.footer}>
          <About />
        </View>
      </ScrollView>
    </Screen>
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

const styles = StyleSheet.create((theme) => ({
  content: {
    gap: theme.space.lg,
    paddingBottom: theme.space.xl,
  },
  footer: {
    paddingTop: theme.space.md,
  },
  identity: {
    gap: theme.space.xxs,
  },
  actions: {
    gap: theme.space.sm,
    alignItems: "center",
  },
}));
