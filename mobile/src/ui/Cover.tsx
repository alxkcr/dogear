import { useState } from "react";
import { Image, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Text } from "./Text";

type Size = "thumb" | "row" | "shelf" | "detail" | "fill";

type Props = {
  title: string;
  size: Size;
  uri?: string;
};

const TITLE_VARIANT = { thumb: "caption", row: "caption", shelf: "title4", fill: "title4", detail: "title2" } as const;

function clothIndex(title: string, count: number) {
  let sum = 0;
  for (const char of title) {
    sum = (sum * 31 + (char.codePointAt(0) ?? 0)) % 9973;
  }
  return sum % count;
}

export function Cover({ title, size, uri }: Props) {
  const { theme } = useUnistyles();
  const [failed, setFailed] = useState(false);
  styles.useVariants({ size });
  return (
    <View style={[styles.cover, styles.cloth(clothIndex(title, theme.coverCloth.length))]} aria-hidden>
      <View style={styles.spine} />
      <Text variant={TITLE_VARIANT[size]} numberOfLines={4} allowFontScaling={false} style={styles.title}>
        {title}
      </Text>
      <View style={styles.rule} />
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
    opacity: theme.coverOpacity,
    overflow: "hidden",
    boxShadow: theme.shadow.raised,
    gap: theme.space.xs,
    variants: {
      size: {
        thumb: { width: theme.size.cover.thumb.width, padding: theme.space.xs },
        row: { width: theme.size.cover.row.width, padding: theme.space.xs, paddingLeft: theme.space.sm },
        shelf: { width: theme.size.cover.shelf.width, padding: theme.space.sm, paddingLeft: theme.space.md },
        fill: { width: "100%", padding: theme.space.sm, paddingLeft: theme.space.md },
        detail: { width: theme.size.cover.detail.width, padding: theme.space.md, paddingLeft: theme.space.lg },
      },
    },
  },
  cloth: (index: number) => ({
    backgroundColor: theme.coverCloth[index] ?? theme.colors.cover.placeholder,
  }),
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
  rule: {
    width: theme.space.lg,
    height: StyleSheet.hairlineWidth,
    backgroundColor: theme.colors.cover.title,
  },
  image: {
    ...StyleSheet.absoluteFillObject,
  },
}));
