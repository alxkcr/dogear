import { useTranslation } from "react-i18next";
import { AccessibilityInfo, Switch, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { useUpdateProfile, type Profile } from "../auth/account";
import { formText, problemFromError } from "../auth/problems";
import { Icon } from "../ui/Icon";
import { Text } from "../ui/Text";

export function PublicProfileSwitch({ profile }: { profile: Profile }) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const update = useUpdateProfile();
  const isPublic = (update.isPending ? update.variables.visibility : profile.visibility) === "PUBLIC";
  const problem = update.error ? problemFromError(update.error).form : undefined;
  const failure =
    problem?.key === "emailNotVerified" ? t("settings.publicProfileUnverified") : formText(t, problem);

  const change = (next: boolean) =>
    update.mutate(
      { visibility: next ? "PUBLIC" : "PRIVATE" },
      {
        onSuccess: () =>
          AccessibilityInfo.announceForAccessibility(t(next ? "settings.nowPublic" : "settings.nowPrivate")),
      },
    );

  return (
    <View style={styles.setting}>
      <View style={styles.row}>
        <Text variant="label" style={styles.label} accessibilityElementsHidden importantForAccessibility="no">
          {t("settings.publicProfile")}
        </Text>
        <Switch
          accessibilityLabel={t("settings.publicProfile")}
          accessibilityHint={t("settings.publicProfileHint")}
          value={isPublic}
          onValueChange={change}
          hitSlop={{ top: theme.space.xs, bottom: theme.space.xs }}
          trackColor={{ true: theme.colors.fill.accent, false: theme.colors.line.control }}
          thumbColor={theme.colors.background.raised}
          ios_backgroundColor={theme.colors.line.control}
        />
      </View>
      <Text variant="callout" tone="secondary">
        {t("settings.publicProfileHint")}
      </Text>
      {failure ? (
        <View style={styles.failure} accessibilityRole="alert">
          <Icon name="alert" size="small" color={theme.colors.text.error} />
          <Text variant="callout" tone="error" style={styles.label}>
            {failure}
          </Text>
        </View>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create((theme) => ({
  setting: {
    gap: theme.space.xs,
  },
  row: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.md,
    minHeight: theme.size.control,
  },
  label: {
    flex: 1,
  },
  failure: {
    flexDirection: "row",
    gap: theme.space.xs,
    alignItems: "flex-start",
  },
}));
