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
  const router = useRouter();
  const queryClient = useQueryClient();
  const signedIn = useSessionStatus() === "signedIn";
  const verify = useMutation({
    mutationFn: verifyEmail,
    onSuccess: (outcome) => {
      if (outcome === "confirmed") {
        AccessibilityInfo.announceForAccessibility(t("verifyEmail.confirmed.title"));
        return queryClient.invalidateQueries({ queryKey: PROFILE_QUERY_KEY });
      }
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
          action={<Button label={t("common.retry")} busy={verify.isPending} onPress={() => mutate(token)} />}
        />
      ) : outcome === "confirmed" ? (
        <StateMessage
          title={t("verifyEmail.confirmed.title")}
          body={t("verifyEmail.confirmed.body")}
          action={
            signedIn ? (
              <Button label={t("verifyEmail.openProfile")} onPress={() => router.replace("/profile")} />
            ) : (
              <Button label={t("common.searchBooks")} onPress={() => router.replace("/search")} />
            )
          }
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
        action={<Button label={t("verifyEmail.openProfile")} onPress={() => router.replace("/profile")} />}
      />
    );
  }
  return (
    <StateMessage
      title={title}
      body={t("verifyEmail.invalid.body")}
      action={data?.email ? <VerifyEmailBanner email={data.email} /> : undefined}
    />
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
    paddingHorizontal: theme.space.md,
  },
  confirming: {
    alignSelf: "flex-start",
    paddingVertical: theme.space.lg,
  },
}));
