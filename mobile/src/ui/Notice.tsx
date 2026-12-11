import type { ReactNode } from "react";
import { View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Icon, type IconName } from "./Icon";
import { Text } from "./Text";

type Props = {
  message: string;
  tone?: "neutral" | "error";
  icon?: IconName;
  action?: ReactNode;
};

export function Notice({ message, tone = "neutral", icon, action }: Props) {
  const { theme } = useUnistyles();
  styles.useVariants({ tone });
  const iconName = icon ?? (tone === "error" ? "alert" : undefined);
  return (
    <View style={styles.notice} accessibilityRole={tone === "error" ? "alert" : undefined}>
      <View style={styles.row}>
        {iconName ? (
          <Icon name={iconName} size="small" color={tone === "error" ? theme.colors.text.error : theme.colors.text.primary} />
        ) : null}
        <Text variant="callout" style={styles.message}>
          {message}
        </Text>
      </View>
      {action}
    </View>
  );
}

const styles = StyleSheet.create((theme) => ({
  notice: {
    gap: theme.space.xs,
    padding: theme.space.sm,
    borderRadius: theme.radius.card,
    variants: {
      tone: {
        neutral: { backgroundColor: theme.colors.background.raised },
        error: { backgroundColor: theme.colors.background.error },
      },
    },
  },
  row: {
    flexDirection: "row",
    gap: theme.space.xs,
    alignItems: "flex-start",
  },
  message: {
    flex: 1,
  },
}));
