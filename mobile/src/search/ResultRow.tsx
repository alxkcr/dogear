import { useTranslation } from "react-i18next";
import { View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Cover } from "../ui/Cover";
import { Icon } from "../ui/Icon";
import { Text } from "../ui/Text";
import type { SearchResult } from "./useBookSearch";

export function ResultRow({ book }: { book: SearchResult }) {
  const { t, i18n } = useTranslation();
  const { theme } = useUnistyles();
  const title = book.title ?? "";
  const byline = [book.authors?.map((author) => author.name).join(", "), book.firstPublishYear]
    .filter(Boolean)
    .join(" · ");
  const reviewCount = book.reviewCount ?? 0;
  const rating =
    book.averageRating !== undefined && reviewCount > 0
      ? new Intl.NumberFormat(i18n.language, { minimumFractionDigits: 1, maximumFractionDigits: 1 }).format(
          book.averageRating,
        )
      : undefined;
  const fromOpenLibrary = book.source === "openlibrary";
  const label = [
    title,
    byline,
    rating ? t("search.rating", { rating, count: reviewCount }) : undefined,
    fromOpenLibrary ? t("search.openLibrary") : undefined,
  ]
    .filter(Boolean)
    .join(", ");

  return (
    <View style={styles.row} accessible accessibilityLabel={label}>
      <Cover title={title} size="row" />
      <View style={styles.body}>
        <Text variant="title3">{title}</Text>
        {byline ? (
          <Text variant="callout" tone="secondary">
            {byline}
          </Text>
        ) : null}
        {rating ? (
          <View style={styles.meta}>
            <Icon name="star" size="small" color={theme.colors.text.primary} filled />
            <Text variant="footnote" tone="secondary">
              {rating}
            </Text>
          </View>
        ) : null}
        {fromOpenLibrary ? (
          <View style={styles.meta}>
            <Icon name="globe" size="small" color={theme.colors.text.secondary} />
            <Text variant="footnote" tone="secondary">
              {t("search.openLibrary")}
            </Text>
          </View>
        ) : null}
      </View>
    </View>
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
  body: {
    flex: 1,
    gap: theme.space.xxs,
  },
  meta: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.xxs,
  },
}));
