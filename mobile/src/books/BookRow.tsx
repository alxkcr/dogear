import { useTranslation } from "react-i18next";
import { View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Cover } from "../ui/Cover";
import { LinkPressable } from "../ui/Links";
import { Icon } from "../ui/Icon";
import { Text } from "../ui/Text";
import { bookHref, formatByline, formatRating } from "./format";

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

export function BookRow({ book, layout = "row" }: { book: RowBook; layout?: "row" | "tile" }) {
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

  if (layout === "tile") {
    const tile = (
      <>
        <Cover title={title} size="fill" uri={book.cover?.medium} />
        <View style={styles.caption}>
          <Text variant="title4" numberOfLines={2}>
            {title}
          </Text>
          {book.authors?.[0]?.name ? (
            <Text variant="footnote" tone="secondary" numberOfLines={1}>
              {book.authors[0].name}
            </Text>
          ) : null}
        </View>
      </>
    );
    return href ? (
      <LinkPressable
        href={href}
        accessibilityLabel={label}
        style={({ pressed }) => [styles.tile, pressed && styles.tilePressed]}
      >
        {tile}
      </LinkPressable>
    ) : (
      <View accessible accessibilityLabel={label} style={styles.tile}>
        {tile}
      </View>
    );
  }

  const content = (
    <>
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
    </>
  );

  return href ? (
    <LinkPressable
      href={href}
      accessibilityLabel={label}
      style={({ pressed }) => [styles.row, pressed && styles.pressed]}
    >
      {content}
    </LinkPressable>
  ) : (
    <View accessible accessibilityLabel={label} style={styles.row}>
      {content}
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
  pressed: {
    backgroundColor: theme.colors.background.sunken,
  },
  tile: {
    gap: theme.space.xs,
  },
  tilePressed: {
    backgroundColor: theme.colors.background.sunken,
  },
  caption: {
    gap: theme.space.xxs,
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
