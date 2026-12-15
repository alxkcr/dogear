import { useRouter } from "expo-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, FlatList, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { Button } from "../ui/Button";
import { ListSkeleton } from "../ui/ListSkeleton";
import { Notice } from "../ui/Notice";
import { Screen } from "../ui/Screen";
import { StateMessage } from "../ui/StateMessage";
import { ProgressSheet } from "./ProgressSheet";
import { ReadingRow } from "./ReadingRow";
import { useCurrentlyReading, type Reading } from "./queries";

export function ReadingScreen() {
  const { t } = useTranslation();
  const router = useRouter();
  const reading = useCurrentlyReading();
  const [updating, setUpdating] = useState<Reading>();
  const [notice, setNotice] = useState<string>();
  const changed = notice ? <Notice icon="check" message={notice} /> : null;

  const open = (book: Reading) => {
    setNotice(undefined);
    setUpdating(book);
  };

  const done = (message: string) => {
    setUpdating(undefined);
    setNotice(message);
    AccessibilityInfo.announceForAccessibility(message);
  };

  let content;
  if (reading.isPending) {
    content = <ListSkeleton label={t("reading.loading")} />;
  } else if (!reading.data) {
    content = (
      <StateMessage
        tone="error"
        title={t("reading.errorTitle")}
        body={t("reading.errorBody")}
        action={<Button kind="secondary" label={t("common.retry")} onPress={() => reading.refetch()} />}
      />
    );
  } else if (reading.data.length === 0) {
    content = (
      <>
        {changed}
        <StateMessage
          title={t("reading.emptyTitle")}
          body={t("reading.emptyBody")}
          action={
            <View style={styles.actions}>
              <Button label={t("reading.searchBooks")} onPress={() => router.navigate("/search")} />
              <Button kind="secondary" label={t("reading.seeRecommendations")} onPress={() => router.navigate("/discover")} />
            </View>
          }
        />
      </>
    );
  } else {
    content = (
      <FlatList
        testID="reading-list"
        style={styles.list}
        contentContainerStyle={styles.content}
        data={reading.data}
        keyExtractor={(book, index) => book.bookId ?? String(index)}
        renderItem={({ item }) => <ReadingRow reading={item} onPress={() => open(item)} />}
        ListHeaderComponent={changed ? <View style={styles.header}>{changed}</View> : undefined}
      />
    );
  }

  return (
    <Screen title={t("tabs.reading")}>
      {content}
      {updating ? <ProgressSheet reading={updating} onClose={() => setUpdating(undefined)} onDone={done} /> : null}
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
    paddingBottom: theme.space.xs,
  },
  actions: {
    gap: theme.space.sm,
    alignItems: "flex-start",
  },
}));
