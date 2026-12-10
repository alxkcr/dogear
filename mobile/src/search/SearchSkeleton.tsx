import { useEffect, useState } from "react";
import { View } from "react-native";
import { StyleSheet } from "react-native-unistyles";

const SHOW_AFTER_MS = 1000;
const ROWS = [0.7, 0.55, 0.65, 0.5];

export function SearchSkeleton({ label }: { label: string }) {
  const [visible, setVisible] = useState(false);
  useEffect(() => {
    const timer = setTimeout(() => setVisible(true), SHOW_AFTER_MS);
    return () => clearTimeout(timer);
  }, []);

  if (!visible) {
    return null;
  }
  return (
    <View accessible accessibilityLabel={label} accessibilityRole="progressbar">
      {ROWS.map((width) => (
        <View key={width} style={styles.row}>
          <View style={styles.cover} />
          <View style={styles.lines}>
            <View style={[styles.line, { width: `${width * 100}%` }]} />
            <View style={[styles.line, { width: `${width * 60}%` }]} />
          </View>
        </View>
      ))}
    </View>
  );
}

const styles = StyleSheet.create((theme) => ({
  row: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.md,
    paddingVertical: theme.space.sm,
  },
  cover: {
    width: theme.size.cover.row.width,
    aspectRatio: theme.size.coverAspect,
    borderRadius: theme.radius.cover,
    backgroundColor: theme.colors.background.sunken,
  },
  lines: {
    flex: 1,
    gap: theme.space.xs,
  },
  line: {
    height: theme.space.sm,
    borderRadius: theme.radius.chip,
    backgroundColor: theme.colors.background.sunken,
  },
}));
