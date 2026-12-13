import type { Href } from "expo-router";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Icon } from "../ui/Icon";
import { LinkPressable } from "../ui/Links";
import { Text } from "../ui/Text";

type Props = {
  label: string;
  href: Href;
  tone?: "primary" | "error";
};

export function SettingsRow({ label, href, tone = "primary" }: Props) {
  const { theme } = useUnistyles();
  return (
    <LinkPressable
      href={href}
      accessibilityLabel={label}
      style={({ pressed }) => [styles.row, pressed && styles.pressed]}
    >
      <Text tone={tone} style={styles.label}>
        {label}
      </Text>
      <Icon name="right" size="small" color={theme.colors.text[tone === "error" ? "error" : "secondary"]} />
    </LinkPressable>
  );
}

const styles = StyleSheet.create((theme) => ({
  row: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.md,
    minHeight: theme.size.control,
    paddingVertical: theme.space.sm,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: theme.colors.line.divider,
  },
  pressed: {
    backgroundColor: theme.colors.background.sunken,
  },
  label: {
    flex: 1,
  },
}));
