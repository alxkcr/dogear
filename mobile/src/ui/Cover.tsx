import { useState } from "react";
import { Image, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { Text } from "./Text";

type Props = {
  title: string;
  size: "thumb" | "row" | "detail";
  uri?: string;
};

export function Cover({ title, size, uri }: Props) {
  const [failed, setFailed] = useState(false);
  styles.useVariants({ size });
  return (
    <View style={styles.cover} accessible={false} importantForAccessibility="no-hide-descendants">
      <View style={styles.spine} />
      <Text variant={size === "detail" ? "title3" : "caption"} numberOfLines={4} allowFontScaling={false} style={styles.title}>
        {title}
      </Text>
      {uri && !failed ? (
        <Image testID="cover-image" source={{ uri }} resizeMode="cover" onError={() => setFailed(true)} style={styles.image} />
      ) : null}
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
    boxShadow: theme.shadow.raised,
    variants: {
      size: {
        thumb: { width: theme.size.cover.thumb.width, padding: theme.space.xs },
        row: { width: theme.size.cover.row.width, padding: theme.space.xs },
        detail: { width: theme.size.cover.detail.width, padding: theme.space.md },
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
  image: {
    ...StyleSheet.absoluteFillObject,
  },
}));
