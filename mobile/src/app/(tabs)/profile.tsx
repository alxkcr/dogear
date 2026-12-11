import { useTranslation } from "react-i18next";
import { View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { legalUrl } from "../../config";
import { ExternalLink } from "../../ui/Links";
import { Screen } from "../../ui/Screen";
import { StateMessage } from "../../ui/StateMessage";

export default function ProfileTab() {
  const { t, i18n } = useTranslation();
  return (
    <Screen title={t("tabs.profile")}>
      <StateMessage title={t("profile.emptyTitle")} body={t("profile.emptyBody")} />
      <View style={styles.legal}>
        <ExternalLink label={t("profile.impressum")} url={legalUrl("impressum", i18n.language)} />
        <ExternalLink label={t("profile.privacy")} url={legalUrl("privacy", i18n.language)} />
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create((theme) => ({
  legal: {
    gap: theme.space.xs,
    paddingBottom: theme.space.md,
  },
}));
