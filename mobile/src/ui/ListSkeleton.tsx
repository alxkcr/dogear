import { View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { useShowAfterDelay } from "./useShowAfterDelay";

const ROWS = [0.7, 0.55, 0.65, 0.5];
const TILES = [0, 1, 2, 3, 4, 5];

export function ListSkeleton({ label, layout = "rows" }: { label: string; layout?: "rows" | "grid" }) {
  const visible = useShowAfterDelay();

  if (!visible) {
    return null;
  }
  if (layout === "grid") {
    return (
      <View accessible accessibilityLabel={label} accessibilityRole="progressbar" style={styles.grid}>
        {TILES.map((tile) => (
          <View key={tile} style={styles.tile} />
        ))}
      </View>
    );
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
  grid: {
    flexDirection: "row",
    flexWrap: "wrap",
    gap: theme.space.md,
  },
  tile: {
    width: theme.size.cover.shelf.width,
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
