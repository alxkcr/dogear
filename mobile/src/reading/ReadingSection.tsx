import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, FlatList, Pressable, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { formatByline } from "../books/format";
import { Button } from "../ui/Button";
import { Cover } from "../ui/Cover";
import { Notice } from "../ui/Notice";
import { Text } from "../ui/Text";
import { formatLastRead, progressParams } from "./format";
import { ProgressSheet } from "./ProgressSheet";
import { useCurrentlyReading, type Reading } from "./queries";

export function ReadingSection() {
  const { t } = useTranslation();
  const reading = useCurrentlyReading();
  const [updating, setUpdating] = useState<Reading>();
  const [notice, setNotice] = useState<string>();

  const open = (book: Reading) => {
    setNotice(undefined);
    setUpdating(book);
  };

  const done = (message: string) => {
    setUpdating(undefined);
    setNotice(message);
    AccessibilityInfo.announceForAccessibility(message);
  };

  if (reading.isPending) {
    return null;
  }

  let content;
  if (!reading.data) {
    content = (
      <Notice
        tone="error"
        message={t("reading.errorTitle")}
        action={<Button kind="secondary" label={t("common.retry")} onPress={() => reading.refetch()} />}
      />
    );
  } else if (reading.data.length === 0) {
    content = (
      <View style={styles.empty}>
        <Text variant="title3">{t("reading.emptyTitle")}</Text>
        <Text variant="callout" tone="secondary">
          {t("reading.emptyBody")}
        </Text>
      </View>
    );
  } else {
    content = (
      <FlatList
        testID="reading-list"
        horizontal
        showsHorizontalScrollIndicator={false}
        style={styles.list}
        contentContainerStyle={styles.cards}
        data={reading.data}
        keyExtractor={(book, index) => book.bookId ?? String(index)}
        renderItem={({ item }) => <ReadingCard reading={item} onPress={() => open(item)} />}
      />
    );
  }

  return (
    <View style={styles.section}>
      <Text variant="title2" accessibilityRole="header">
        {t("home.readingTitle")}
      </Text>
      {notice ? <Notice icon="check" message={notice} /> : null}
      {content}
      {updating ? <ProgressSheet reading={updating} onClose={() => setUpdating(undefined)} onDone={done} /> : null}
    </View>
  );
}

function ReadingCard({ reading, onPress }: { reading: Reading; onPress: () => void }) {
  const { t, i18n } = useTranslation();
  const title = reading.title ?? "";
  const pages = progressParams(reading, i18n.language);
  const details = [
    formatByline(reading.authors, undefined),
    t("reading.progressLabel", pages),
    formatLastRead(reading.lastReadAt, t, i18n.language),
  ]
    .filter(Boolean)
    .join(", ");

  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={t("reading.row", { title, details })}
      onPress={onPress}
      style={({ pressed }) => [styles.card, pressed && styles.pressed]}
    >
      <Cover title={title} size="shelf" uri={reading.coverUrl} />
      <Text variant="title4" numberOfLines={2}>
        {title}
      </Text>
      <Text variant="footnote" tone="secondary">
        {t("reading.progress", pages)}
      </Text>
    </Pressable>
  );
}

const styles = StyleSheet.create((theme) => ({
  section: {
    gap: theme.space.sm,
  },
  empty: {
    gap: theme.space.xxs,
  },
  list: {
    flexGrow: 0,
    marginHorizontal: -theme.space.md,
  },
  cards: {
    gap: theme.space.sm,
    paddingHorizontal: theme.space.md,
    paddingVertical: theme.space.xxs,
  },
  card: {
    width: theme.size.cover.shelf.width + theme.space.sm * 2,
    gap: theme.space.xs,
    padding: theme.space.sm,
    borderRadius: theme.radius.card,
    backgroundColor: theme.colors.background.raised,
    boxShadow: theme.shadow.raised,
  },
  pressed: {
    backgroundColor: theme.colors.background.sunken,
  },
}));
