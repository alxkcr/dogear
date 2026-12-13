import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { useEffect, useRef } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, ActivityIndicator, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Button } from "../ui/Button";
import { StateMessage } from "../ui/StateMessage";
import { useShowAfterDelay } from "../ui/useShowAfterDelay";
import { PROFILE_QUERY_KEY, useProfile, verifyEmail } from "./account";
import { formText, problemFromError } from "./problems";
import { useSessionStatus } from "./SessionProvider";
import { VerifyEmailBanner } from "./VerifyEmailBanner";

export function VerifyEmailScreen({ token }: { token?: string }) {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const signedIn = useSessionStatus() === "signedIn";
  const verify = useMutation({
    mutationFn: verifyEmail,
    onSuccess: (outcome) => {
      if (outcome === "invalidLink") {
        AccessibilityInfo.announceForAccessibility(t("verifyEmail.invalid.title"));
        return;
      }
      AccessibilityInfo.announceForAccessibility(t("verifyEmail.confirmed.title"));
      return queryClient.invalidateQueries({ queryKey: PROFILE_QUERY_KEY });
    },
  });
  const { mutate } = verify;
  const redeemed = useRef<string>(undefined);

  useEffect(() => {
    if (token && redeemed.current !== token) {
      redeemed.current = token;
      mutate(token);
    }
  }, [token, mutate]);

  const outcome = token ? verify.data : "invalidLink";

  return (
    <View style={styles.screen}>
      {verify.isError && token ? (
        <StateMessage
          tone="error"
          title={t("verifyEmail.error")}
          body={formText(t, problemFromError(verify.error).form) ?? t("auth.problem.unexpected")}
          action={
            <View style={styles.actions}>
              <Button label={t("common.retry")} onPress={() => mutate(token)} />
              <WayOut signedIn={signedIn} kind="secondary" />
            </View>
          }
        />
      ) : outcome === "confirmed" ? (
        <StateMessage
          title={t("verifyEmail.confirmed.title")}
          body={t("verifyEmail.confirmed.body")}
          action={<WayOut signedIn={signedIn} />}
        />
      ) : outcome === "invalidLink" ? (
        <InvalidLink signedIn={signedIn} />
      ) : (
        <Confirming />
      )}
    </View>
  );
}

function InvalidLink({ signedIn }: { signedIn: boolean }) {
  const { t } = useTranslation();
  const router = useRouter();
  const { data } = useProfile();
  const title = t("verifyEmail.invalid.title");

  if (!signedIn) {
    return (
      <StateMessage
        title={title}
        body={t("verifyEmail.invalid.signedOut")}
        action={<Button label={t("auth.logIn")} onPress={() => router.push("/sign-in")} />}
      />
    );
  }
  if (data?.email && data.emailVerified) {
    return (
      <StateMessage
        title={title}
        body={t("verifyEmail.invalid.alreadyConfirmed", { email: data.email })}
        action={<WayOut signedIn />}
      />
    );
  }
  return (
    <StateMessage
      title={title}
      body={t("verifyEmail.invalid.body")}
      action={
        <View style={styles.actions}>
          {data?.email ? <VerifyEmailBanner email={data.email} /> : null}
          <WayOut signedIn kind="secondary" />
        </View>
      }
    />
  );
}

function WayOut({ signedIn, kind }: { signedIn: boolean; kind?: "secondary" }) {
  const { t } = useTranslation();
  const router = useRouter();
  return signedIn ? (
    <Button kind={kind} label={t("verifyEmail.openProfile")} onPress={() => router.replace("/profile")} />
  ) : (
    <Button kind={kind} label={t("common.searchBooks")} onPress={() => router.replace("/search")} />
  );
}

function Confirming() {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const visible = useShowAfterDelay();
  return visible ? (
    <ActivityIndicator
      style={styles.confirming}
      color={theme.colors.text.secondary}
      accessibilityLabel={t("verifyEmail.confirming")}
    />
  ) : null;
}

const styles = StyleSheet.create((theme, runtime) => ({
  screen: {
    flex: 1,
    backgroundColor: theme.colors.background.canvas,
    paddingTop: runtime.insets.top + theme.space.lg,
    paddingBottom: runtime.insets.bottom + theme.space.lg,
    paddingHorizontal: theme.space.md,
  },
  actions: {
    alignSelf: "stretch",
    alignItems: "flex-start",
    gap: theme.space.sm,
  },
  confirming: {
    alignSelf: "flex-start",
    paddingVertical: theme.space.lg,
  },
}));
