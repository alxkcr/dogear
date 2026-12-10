import type { ReactNode } from "react";
import { View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { Text } from "./Text";

type Props = {
  title: string;
  children: ReactNode;
};

export function Screen({ title, children }: Props) {
  return (
    <View style={styles.screen}>
      <Text variant="display" accessibilityRole="header" style={styles.title}>
        {title}
      </Text>
      {children}
    </View>
  );
}

const styles = StyleSheet.create((theme, runtime) => ({
  screen: {
    flex: 1,
    backgroundColor: theme.colors.background.canvas,
    paddingTop: runtime.insets.top + theme.space.xs,
    paddingHorizontal: theme.space.md,
    gap: theme.space.md,
  },
  title: {
    marginTop: theme.space.xs,
  },
}));
