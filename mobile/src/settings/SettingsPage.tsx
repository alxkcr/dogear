import type { ReactNode } from "react";
import { ScrollView, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { Text } from "../ui/Text";

type Props = {
  title: string;
  body?: string;
  children?: ReactNode;
};

export function SettingsPage({ title, body, children }: Props) {
  return (
    <ScrollView
      style={styles.screen}
      contentContainerStyle={styles.content}
      keyboardShouldPersistTaps="handled"
      keyboardDismissMode="interactive"
    >
      <View style={styles.intro}>
        <Text variant="title1" accessibilityRole="header">
          {title}
        </Text>
        {body ? <Text tone="secondary">{body}</Text> : null}
      </View>
      {children}
    </ScrollView>
  );
}

const styles = StyleSheet.create((theme, runtime) => ({
  screen: {
    flex: 1,
    backgroundColor: theme.colors.background.canvas,
  },
  content: {
    paddingTop: theme.space.xs,
    paddingHorizontal: theme.space.md,
    paddingBottom: runtime.insets.bottom + theme.space.xl,
    gap: theme.space.lg,
  },
  intro: {
    gap: theme.space.xs,
  },
}));
