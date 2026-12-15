import { useTranslation } from "react-i18next";
import { Pressable, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { formatByline } from "../books/format";
import { Cover } from "../ui/Cover";
import { Text } from "../ui/Text";
import { formatLastRead, formatPercent } from "./format";
import type { Reading } from "./queries";

type Props = {
  reading: Reading;
  onPress: () => void;
};

export function ReadingRow({ reading, onPress }: Props) {
  const { t, i18n } = useTranslation();
  const title = reading.title ?? "";
  const byline = formatByline(reading.authors, undefined);
  const pages = { page: reading.currentPage ?? 0, total: reading.totalPages ?? 0, percent: formatPercent(reading.percentage, i18n.language) };
  const lastRead = formatLastRead(reading.lastReadAt, t, i18n.language);
  const details = [byline, t("reading.progressLabel", pages), lastRead].filter(Boolean).join(", ");

  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={t("reading.row", { title, details })}
      onPress={onPress}
      style={({ pressed }) => [styles.row, pressed && styles.pressed]}
    >
      <Cover title={title} size="row" uri={reading.coverUrl} />
      <View style={styles.body}>
        <View style={styles.heading}>
          <Text variant="title3">{title}</Text>
          {byline ? (
            <Text variant="callout" tone="secondary">
              {byline}
            </Text>
          ) : null}
        </View>
        <View style={styles.track}>
          <View style={[styles.fill, { width: `${Math.min(100, Math.max(0, reading.percentage ?? 0))}%` }]} />
        </View>
        <Text variant="callout">{t("reading.progress", pages)}</Text>
        {lastRead ? (
          <Text variant="footnote" tone="secondary">
            {lastRead}
          </Text>
        ) : null}
      </View>
    </Pressable>
  );
}

const styles = StyleSheet.create((theme) => ({
  row: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.md,
    paddingVertical: theme.space.sm,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: theme.colors.line.divider,
  },
  pressed: {
    backgroundColor: theme.colors.background.sunken,
  },
  body: {
    flex: 1,
    gap: theme.space.xs,
  },
  heading: {
    gap: theme.space.xxs,
  },
  track: {
    height: theme.size.progress,
    borderRadius: theme.radius.pill,
    backgroundColor: theme.colors.line.divider,
    overflow: "hidden",
  },
  fill: {
    height: "100%",
    backgroundColor: theme.colors.fill.inverse,
  },
}));
