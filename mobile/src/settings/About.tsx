import { useTranslation } from "react-i18next";
import { View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { version } from "../../package.json";
import { LegalLinks } from "../ui/LegalLinks";
import { Text } from "../ui/Text";
import { SettingsRow } from "./SettingsRow";

export function About() {
  const { t } = useTranslation();
  return (
    <View style={styles.about}>
      <Text variant="title3" accessibilityRole="header">
        {t("settings.about")}
      </Text>
      <SettingsRow label={t("settings.licenses")} href="/licenses" />
      <LegalLinks />
      <Text variant="footnote" tone="secondary">
        {t("settings.version", { version })}
      </Text>
    </View>
  );
}

const styles = StyleSheet.create((theme) => ({
  about: {
    gap: theme.space.xs,
    paddingBottom: theme.space.lg,
  },
}));
