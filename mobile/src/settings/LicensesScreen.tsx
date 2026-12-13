import { useTranslation } from "react-i18next";
import { Linking, Pressable, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { Text } from "../ui/Text";
import licenses from "./licenses.json";
import { SettingsPage } from "./SettingsPage";

const NPM_PACKAGE_URL = "https://www.npmjs.com/package/";

export function LicensesScreen() {
  const { t } = useTranslation();
  return (
    <SettingsPage title={t("settings.licenses")} body={t("settings.licensesBody")}>
      <View>
        {licenses.map(({ name, license }) => (
          <Pressable
            key={name}
            accessibilityRole="link"
            accessibilityLabel={t("settings.licenseOf", { name, license })}
            accessibilityHint={t("links.opensInBrowser")}
            onPress={() => Linking.openURL(`${NPM_PACKAGE_URL}${name}`)}
            style={({ pressed }) => [styles.row, pressed && styles.pressed]}
          >
            <Text style={styles.name}>{name}</Text>
            <Text variant="callout" tone="secondary">
              {license}
            </Text>
          </Pressable>
        ))}
      </View>
    </SettingsPage>
  );
}

const styles = StyleSheet.create((theme) => ({
  row: {
    flexDirection: "row",
    flexWrap: "wrap",
    alignItems: "center",
    justifyContent: "space-between",
    columnGap: theme.space.md,
    minHeight: theme.size.control,
    paddingVertical: theme.space.sm,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: theme.colors.line.divider,
  },
  pressed: {
    backgroundColor: theme.colors.background.sunken,
  },
  name: {
    flexShrink: 1,
  },
}));
