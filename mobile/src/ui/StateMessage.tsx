import type { ReactNode } from "react";
import { ScrollView, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Icon } from "./Icon";
import { Text } from "./Text";

type Props = {
  title: string;
  body: string;
  tone?: "neutral" | "error";
  action?: ReactNode;
};

export function StateMessage({ title, body, tone = "neutral", action }: Props) {
  const { theme } = useUnistyles();
  return (
    <ScrollView keyboardShouldPersistTaps="handled" keyboardDismissMode="on-drag">
      <View style={styles.state} accessibilityRole={tone === "error" ? "alert" : undefined}>
        {tone === "error" ? <Icon name="alert" color={theme.colors.text.error} /> : null}
        <Text variant="title2" accessibilityRole="header">
          {title}
        </Text>
        <Text tone="secondary">{body}</Text>
        {action}
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create((theme) => ({
  state: {
    gap: theme.space.sm,
    paddingVertical: theme.space.lg,
    alignItems: "flex-start",
  },
}));
