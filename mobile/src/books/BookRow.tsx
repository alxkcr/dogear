import { Link } from "expo-router";
import { useTranslation } from "react-i18next";
import { Pressable, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Cover } from "../ui/Cover";
import { Icon } from "../ui/Icon";
import { Text } from "../ui/Text";
import { bookHref, byline as formatByline, formatRating } from "./format";

export type RowBook = {
  id?: string;
  openLibraryKey?: string;
  title?: string;
  authors?: { name?: string }[];
  firstPublishYear?: number;
  averageRating?: number;
  reviewCount?: number;
  source?: "dogear" | "openlibrary";
  cover?: { medium?: string };
};

export function BookRow({ book }: { book: RowBook }) {
  const { t, i18n } = useTranslation();
  const { theme } = useUnistyles();
  const title = book.title ?? "";
  const byline = formatByline(book.authors, book.firstPublishYear);
  const reviewCount = book.reviewCount ?? 0;
  const rating = formatRating(book.averageRating, reviewCount, i18n.language);
  const fromOpenLibrary = book.source === "openlibrary";
  const label = [
    title,
    byline,
    rating ? t("book.rating", { rating, count: reviewCount }) : undefined,
    fromOpenLibrary ? t("search.openLibrary") : undefined,
  ]
    .filter(Boolean)
    .join(", ");
  const href = bookHref(book);

  const row = (
    <Pressable
      accessibilityRole={href ? "link" : undefined}
      accessibilityLabel={label}
      disabled={!href}
      style={({ pressed }) => [styles.row, pressed && styles.pressed]}
    >
      <Cover title={title} size="row" uri={book.cover?.medium} />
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
    </Pressable>
  );

  return href ? (
    <Link href={href} asChild>
      {row}
    </Link>
  ) : (
    row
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
    gap: theme.space.xxs,
  },
  meta: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.xxs,
  },
}));
