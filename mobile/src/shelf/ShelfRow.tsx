import { useTranslation } from "react-i18next";
import { Pressable, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { bookHref, formatByline } from "../books/format";
import { Cover } from "../ui/Cover";
import { Icon } from "../ui/Icon";
import { LinkPressable } from "../ui/Links";
import { Text } from "../ui/Text";
import type { ShelfEntry } from "./queries";

type Props = {
  entry: ShelfEntry;
  onActions: () => void;
};

export function ShelfRow({ entry, onActions }: Props) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const book = entry.book ?? {};
  const title = book.title ?? "";
  const byline = formatByline(book.authors, undefined);
  const href = bookHref(book);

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
      </View>
    </>
  );

  return (
    <View style={styles.row}>
      {href ? (
        <LinkPressable
          href={href}
          accessibilityLabel={[title, byline].filter(Boolean).join(", ")}
          style={({ pressed }) => [styles.book, pressed && styles.pressed]}
        >
          {content}
        </LinkPressable>
      ) : (
        <View style={styles.book}>{content}</View>
      )}
      <Pressable
        accessibilityRole="button"
        accessibilityLabel={t("shelf.actionsFor", { title })}
        onPress={onActions}
        style={({ pressed }) => [styles.actions, pressed && styles.pressed]}
      >
        <Icon name="more" color={theme.colors.text.primary} />
      </Pressable>
    </View>
  );
}

const styles = StyleSheet.create((theme) => ({
  row: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.xs,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: theme.colors.line.divider,
  },
  book: {
    flex: 1,
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.md,
    paddingVertical: theme.space.sm,
  },
  body: {
    flex: 1,
    gap: theme.space.xxs,
  },
  actions: {
    minWidth: theme.size.control,
    minHeight: theme.size.control,
    alignItems: "center",
    justifyContent: "center",
    borderRadius: theme.radius.control,
  },
  pressed: {
    backgroundColor: theme.colors.background.sunken,
  },
}));
