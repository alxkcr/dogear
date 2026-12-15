import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Redirect } from "expo-router";
import { useState, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, ActivityIndicator, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { IDENTITIES_QUERY_KEY, linkIdentity, unlinkIdentity, useIdentities, type Identity } from "../auth/account";
import { formText, problemFromError } from "../auth/problems";
import { PROVIDERS, providerName, providerOf, type Provider } from "../auth/providers";
import { useSessionStatus } from "../auth/SessionProvider";
import { useProviders } from "../auth/useProviders";
import { Button } from "../ui/Button";
import { Notice } from "../ui/Notice";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { useShowAfterDelay } from "../ui/useShowAfterDelay";
import { SettingsPage } from "./SettingsPage";

export function LoginMethodsScreen() {
  const { t, i18n } = useTranslation();
  const queryClient = useQueryClient();
  const status = useSessionStatus();
  const identities = useIdentities();
  const available = useProviders();
  const [done, setDone] = useState<{ message: string; relink?: Provider }>();

  const report = (message: string, relink?: Provider) => {
    setDone({ message, relink });
    AccessibilityInfo.announceForAccessibility(message);
    return queryClient.invalidateQueries({ queryKey: IDENTITIES_QUERY_KEY });
  };

  const link = useMutation({
    mutationFn: linkIdentity,
    onMutate: (provider) => {
      AccessibilityInfo.announceForAccessibility(t("settings.linking", { provider: providerName(provider) }));
      setDone(undefined);
      unlink.reset();
    },
    onSuccess: (identity, provider) =>
      identity ? report(t("settings.providerLinked", { provider: providerName(provider) })) : undefined,
  });

  const unlink = useMutation({
    mutationFn: (identity: Identity) => unlinkIdentity(identity.id ?? ""),
    onMutate: (identity) => {
      AccessibilityInfo.announceForAccessibility(
        t("settings.unlinking", { provider: providerName(providerOf(identity)) }),
      );
      setDone(undefined);
      link.reset();
    },
    onSuccess: (_, identity) =>
      report(t("settings.providerUnlinked", { provider: providerName(providerOf(identity)) }), providerOf(identity)),
  });

  const failure = link.error
    ? formText(t, problemFromError(link.error).form, link.variables)
    : unlink.error
      ? formText(t, problemFromError(unlink.error).form, unlink.variables && providerOf(unlink.variables))
      : undefined;

  if (status === "signedOut") {
    return <Redirect href="/profile" />;
  }

  const title = t("settings.loginMethods");

  if (identities.isError) {
    return (
      <SettingsPage title={title}>
        <StateMessage
          tone="error"
          title={t("settings.loginMethodsError")}
          body={formText(t, problemFromError(identities.error).form) ?? t("auth.problem.unexpected")}
          action={<Button label={t("common.retry")} onPress={() => identities.refetch()} />}
        />
      </SettingsPage>
    );
  }

  if (!identities.data) {
    return (
      <SettingsPage title={title}>
        <Loading />
      </SettingsPage>
    );
  }

  const linked = identities.data;
  const providers = PROVIDERS.filter(
    (provider) => available.includes(provider) || linked.some((identity) => providerOf(identity) === provider),
  );
  const date = new Intl.DateTimeFormat(i18n.language, { dateStyle: "medium" });
  const busy = link.isPending || unlink.isPending;

  return (
    <SettingsPage title={title} body={t("settings.loginMethodsBody")}>
      {failure ? <Notice tone="error" message={failure} /> : null}
      {done ? (
        <Notice
          message={done.message}
          icon="check"
          action={
            done.relink && available.includes(done.relink) ? (
              <Button
                kind="secondary"
                label={t("settings.linkAgain")}
                onPress={() => done.relink && !busy && link.mutate(done.relink)}
              />
            ) : undefined
          }
        />
      ) : null}
      {providers.length === 0 ? <Text tone="secondary">{t("settings.noLoginMethods")}</Text> : null}
      <View>
        {providers.map((provider) => {
          const name = providerName(provider);
          const ofProvider = linked.filter((identity) => providerOf(identity) === provider);
          if (ofProvider.length === 0) {
            return (
              <MethodRow
                key={provider}
                name={name}
                detail={t("settings.notLinked")}
                action={
                  available.includes(provider) ? (
                    <Button
                      kind="secondary"
                      label={t("settings.link")}
                      accessibilityLabel={t("settings.linkProvider", { provider: name })}
                      onPress={() => !busy && link.mutate(provider)}
                      busy={link.isPending && link.variables === provider}
                    />
                  ) : null
                }
              />
            );
          }
          return ofProvider.map((identity) => (
            <MethodRow
              key={identity.id}
              name={name}
              detail={
                identity.linkedAt
                  ? t("settings.linkedSince", { date: date.format(new Date(identity.linkedAt)) })
                  : undefined
              }
              action={
                <Button
                  kind="secondary"
                  label={t("settings.unlink")}
                  accessibilityLabel={t("settings.unlinkProvider", { provider: name })}
                  onPress={() => !busy && unlink.mutate(identity)}
                  busy={unlink.isPending && unlink.variables?.id === identity.id}
                />
              }
            />
          ));
        })}
      </View>
    </SettingsPage>
  );
}

function MethodRow({ name, detail, action }: { name: string; detail?: string; action: ReactNode }) {
  return (
    <View style={styles.row}>
      <View style={styles.text}>
        <Text>{name}</Text>
        {detail ? (
          <Text variant="callout" tone="secondary">
            {detail}
          </Text>
        ) : null}
      </View>
      {action}
    </View>
  );
}

function Loading() {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const visible = useShowAfterDelay();
  return visible ? (
    <ActivityIndicator color={theme.colors.text.secondary} accessibilityLabel={t("settings.loginMethodsLoading")} />
  ) : null;
}

const styles = StyleSheet.create((theme) => ({
  row: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.md,
    minHeight: theme.size.control,
    paddingVertical: theme.space.sm,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: theme.colors.line.divider,
  },
  text: {
    flex: 1,
    gap: theme.space.xxs,
  },
}));
