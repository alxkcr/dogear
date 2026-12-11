import type { ReactNode } from "react";
import { ScrollView, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";

export function Page({ children }: { children: ReactNode }) {
  return <View style={styles.page}>{children}</View>;
}

export function ScrollPage({ children }: { children: ReactNode }) {
  return (
    <ScrollView style={styles.scroll} contentContainerStyle={styles.content}>
      {children}
    </ScrollView>
  );
}

const styles = StyleSheet.create((theme, runtime) => ({
  page: {
    flex: 1,
    backgroundColor: theme.colors.background.canvas,
    paddingHorizontal: theme.space.md,
  },
  scroll: {
    flex: 1,
    backgroundColor: theme.colors.background.canvas,
  },
  content: {
    paddingHorizontal: theme.space.md,
    paddingTop: theme.space.md,
    paddingBottom: runtime.insets.bottom + theme.space.xl,
    gap: theme.space.xl,
  },
}));
