import { useRouter } from "expo-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, ActivityIndicator, FlatList, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Button } from "../ui/Button";
import { ListSkeleton } from "../ui/ListSkeleton";
import { Notice } from "../ui/Notice";
import { Screen } from "../ui/Screen";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { EntryActions } from "./EntryActions";
import { ShelfRow } from "./ShelfRow";
import { StatusTabs } from "./StatusTabs";
import { SHELF_STATUSES, useShelf, type ShelfEntry, type ShelfStatus } from "./queries";

export function ShelfScreen() {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const router = useRouter();
  const shelf = useShelf();
  const [status, setStatus] = useState<ShelfStatus>("WANT_TO_READ");
  const [acting, setActing] = useState<ShelfEntry>();
  const [notice, setNotice] = useState<string>();
  const lists = SHELF_STATUSES.map((each) => shelf[each]);
  const list = shelf[status];
  const searchBooks = <Button label={t("shelf.searchBooks")} onPress={() => router.navigate("/search")} />;
  const changed = notice ? <Notice icon="check" message={notice} /> : null;

  const openActions = (entry: ShelfEntry) => {
    setNotice(undefined);
    setActing(entry);
  };

  const done = (message: string) => {
    setActing(undefined);
    setNotice(message);
    AccessibilityInfo.announceForAccessibility(message);
  };

  let content;
  if (lists.some((each) => each.isPending)) {
    content = <ListSkeleton label={t("shelf.loading")} />;
  } else if (lists.some((each) => each.isError && !each.data)) {
    content = (
      <StateMessage
        tone="error"
        title={t("shelf.errorTitle")}
        body={t("shelf.errorBody")}
        action={
          <Button
            kind="secondary"
            label={t("common.retry")}
            onPress={() => lists.filter((each) => each.isError).forEach((each) => each.refetch())}
          />
        }
      />
    );
  } else if (lists.every((each) => each.total === 0)) {
    content = (
      <>
        {changed}
        <StateMessage title={t("shelf.emptyTitle")} body={t("shelf.emptyBody")} action={searchBooks} />
      </>
    );
  } else {
    content = (
      <FlatList
        testID="shelf-list"
        style={styles.list}
        contentContainerStyle={styles.content}
        data={list.items}
        keyExtractor={(entry, index) => entry.book?.id ?? String(index)}
        renderItem={({ item }) => <ShelfRow entry={item} onActions={() => openActions(item)} />}
        ListHeaderComponent={
          <View style={styles.header}>
            <StatusTabs
              selected={status}
              counts={{
                WANT_TO_READ: shelf.WANT_TO_READ.total,
                READING: shelf.READING.total,
                READ: shelf.READ.total,
                DID_NOT_FINISH: shelf.DID_NOT_FINISH.total,
              }}
              onSelect={setStatus}
            />
            {changed}
          </View>
        }
        ListEmptyComponent={
          <View style={styles.empty}>
            <Text variant="title2" accessibilityRole="header">
              {t(`shelf.empty.${status}.title`)}
            </Text>
            <Text tone="secondary">{t(`shelf.empty.${status}.body`)}</Text>
            {status === "WANT_TO_READ" ? searchBooks : null}
          </View>
        }
        onEndReachedThreshold={0.5}
        onEndReached={list.loadMore}
        ListFooterComponent={
          list.isFetchingNextPage ? (
            <View style={styles.footer}>
              <ActivityIndicator color={theme.colors.text.secondary} accessibilityLabel={t("common.loadingBooks")} />
            </View>
          ) : list.isFetchNextPageError ? (
            <View style={[styles.footer, styles.inline]} accessibilityRole="alert">
              <Text tone="secondary">{t("common.loadMoreError")}</Text>
              <Button kind="secondary" label={t("common.retry")} onPress={() => list.fetchNextPage()} />
            </View>
          ) : undefined
        }
      />
    );
  }

  return (
    <Screen title={t("tabs.shelf")}>
      {content}
      {acting ? <EntryActions entry={acting} onClose={() => setActing(undefined)} onDone={done} /> : null}
    </Screen>
  );
}

const styles = StyleSheet.create((theme) => ({
  list: {
    flex: 1,
  },
  content: {
    paddingBottom: theme.space.xl,
  },
  header: {
    gap: theme.space.sm,
    paddingBottom: theme.space.xs,
  },
  empty: {
    gap: theme.space.sm,
    paddingVertical: theme.space.lg,
    alignItems: "flex-start",
  },
  inline: {
    gap: theme.space.sm,
    alignItems: "flex-start",
  },
  footer: {
    paddingVertical: theme.space.lg,
  },
}));
