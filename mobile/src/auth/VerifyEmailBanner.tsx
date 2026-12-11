import { useMutation } from "@tanstack/react-query";
import { useTranslation } from "react-i18next";
import { View } from "react-native";
import { Button } from "../ui/Button";
import { Notice } from "../ui/Notice";
import { resendVerification } from "./account";
import { formText, problemFrom } from "./problems";

export function VerifyEmailBanner({ email }: { email: string }) {
  const { t } = useTranslation();
  const resend = useMutation({ mutationFn: () => resendVerification(email) });
  const failure = resend.error ? formText(t, problemFrom(resend.error).form) : undefined;
  return (
    <Notice
      icon="mail"
      message={t("verifyBanner.body")}
      action={
        <View accessibilityLiveRegion="polite">
          {resend.isSuccess ? (
            <Notice icon="check" message={t("verifyBanner.sent", { email })} />
          ) : (
            <Button
              kind="secondary"
              label={t("verifyBanner.resend")}
              busy={resend.isPending}
              onPress={() => resend.mutate()}
            />
          )}
          {failure ? <Notice tone="error" message={failure} /> : null}
        </View>
      }
    />
  );
}
