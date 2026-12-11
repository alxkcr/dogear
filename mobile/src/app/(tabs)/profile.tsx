import { useTranslation } from "react-i18next";
import { View } from "react-native";
import { websiteUrl } from "../../config";
import { ExternalLink } from "../../ui/Links";
import { Screen } from "../../ui/Screen";
import { StateMessage } from "../../ui/StateMessage";

export default function ProfileTab() {
  const { t, i18n } = useTranslation();
  const prefix = i18n.language === "de" ? "/de" : "";
  return (
    <Screen title={t("tabs.profile")}>
      <StateMessage
        title={t("profile.emptyTitle")}
        body={t("profile.emptyBody")}
        action={
          <View>
            <ExternalLink label={t("profile.impressum")} url={`${websiteUrl}${prefix}/impressum`} />
            <ExternalLink label={t("profile.privacy")} url={`${websiteUrl}${prefix}/privacy`} />
          </View>
        }
      />
    </Screen>
  );
}
