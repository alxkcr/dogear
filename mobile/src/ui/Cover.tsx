import { View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { Text } from "./Text";

type Props = {
  title: string;
  size: "thumb" | "row";
};

export function Cover({ title, size }: Props) {
  styles.useVariants({ size });
  return (
    <View style={styles.cover} accessible={false} importantForAccessibility="no-hide-descendants">
      <View style={styles.spine} />
      <Text variant="caption" numberOfLines={4} allowFontScaling={false} style={styles.title}>
        {title}
      </Text>
    </View>
  );
}

const styles = StyleSheet.create((theme) => ({
  cover: {
    aspectRatio: theme.size.coverAspect,
    borderRadius: theme.radius.cover,
    backgroundColor: theme.colors.cover.placeholder,
    opacity: theme.coverOpacity,
    overflow: "hidden",
    padding: theme.space.xs,
    boxShadow: theme.shadow.raised,
    variants: {
      size: {
        thumb: { width: theme.size.cover.thumb.width },
        row: { width: theme.size.cover.row.width },
      },
    },
  },
  spine: {
    position: "absolute",
    top: 0,
    bottom: 0,
    left: 0,
    width: theme.space.xxs,
    backgroundColor: theme.colors.overlay.scrim,
  },
  title: {
    fontFamily: theme.type.title3.fontFamily,
    color: theme.colors.cover.title,
  },
}));
