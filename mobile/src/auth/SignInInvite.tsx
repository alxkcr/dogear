import { useRouter } from "expo-router";
import type { ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { Button } from "../ui/Button";
import { Screen } from "../ui/Screen";
import { StateMessage } from "../ui/StateMessage";

type Props = {
  tab: "reading" | "shelf" | "profile";
  footer?: ReactNode;
};

const GUEST_COPY = {
  reading: "readingGuest",
  shelf: "shelfGuest",
  profile: "guest",
} as const;

export function SignInInvite({ tab, footer }: Props) {
  const { t } = useTranslation();
  const router = useRouter();
  const copy = GUEST_COPY[tab];
  return (
    <Screen title={t(`tabs.${tab}`)}>
      <StateMessage
        title={t(`account.${copy}Title`)}
        body={t(`account.${copy}Body`)}
        action={<Button label={t("auth.logIn")} onPress={() => router.push("/sign-in")} />}
      />
      {footer}
    </Screen>
  );
}
