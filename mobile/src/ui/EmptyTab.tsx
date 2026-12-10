import { useRouter } from "expo-router";
import { useTranslation } from "react-i18next";
import { Button } from "./Button";
import { Screen } from "./Screen";
import { StateMessage } from "./StateMessage";

type Props = {
  tab: "reading" | "shelf" | "discover" | "profile";
  searchAction?: string;
};

export function EmptyTab({ tab, searchAction }: Props) {
  const { t } = useTranslation();
  const router = useRouter();
  return (
    <Screen title={t(`tabs.${tab}`)}>
      <StateMessage
        title={t(`${tab}.emptyTitle`)}
        body={t(`${tab}.emptyBody`)}
        action={searchAction ? <Button label={searchAction} onPress={() => router.navigate("/search")} /> : null}
      />
    </Screen>
  );
}
