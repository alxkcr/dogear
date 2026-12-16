import type { ReactElement } from "react";
import { useTranslation } from "react-i18next";
import { ActivityIndicator, FlatList, useWindowDimensions, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Button } from "../ui/Button";
import { ListSkeleton } from "../ui/ListSkeleton";
import { Text } from "../ui/Text";
import { BookRow, type RowBook } from "./BookRow";
import type { PagedList } from "./queries";

type Props = {
  books: PagedList<RowBook>;
  header: ReactElement;
  empty: ReactElement;
  errorText: string;
  layout?: "rows" | "grid";
};

const LARGE_TEXT = 1.3;

export function BookList({ books, header, empty, errorText, layout = "rows" }: Props) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const { width, fontScale } = useWindowDimensions();
  const columns = layout === "grid" ? (fontScale > LARGE_TEXT ? 2 : 3) : 1;
  const tileWidth = (width - theme.space.md * (columns + 1)) / columns;

  const placeholder = books.isPending ? (
    <ListSkeleton label={t("common.loadingBooks")} layout={layout} />
  ) : books.isError ? (
    <View style={styles.inline} accessibilityRole="alert">
      <Text tone="secondary">{errorText}</Text>
      <Button kind="secondary" label={t("common.retry")} onPress={() => books.refetch()} />
    </View>
  ) : (
    empty
  );

  return (
    <FlatList
      testID="book-list"
      key={columns}
      numColumns={columns}
      columnWrapperStyle={columns > 1 ? styles.shelf : undefined}
      style={styles.list}
      contentContainerStyle={styles.content}
      data={books.items}
      keyExtractor={(book, index) => book.id ?? String(index)}
      renderItem={({ item }) =>
        columns > 1 ? (
          <View style={{ width: tileWidth }}>
            <BookRow book={item} layout="tile" />
          </View>
        ) : (
          <BookRow book={item} />
        )
      }
      ListHeaderComponent={header}
      ListEmptyComponent={placeholder}
      onEndReachedThreshold={0.5}
      onEndReached={books.loadMore}
      ListFooterComponent={
        books.isFetchingNextPage ? (
          <View style={styles.footer}>
            <ActivityIndicator color={theme.colors.text.secondary} accessibilityLabel={t("common.loadingBooks")} />
          </View>
        ) : books.isFetchNextPageError ? (
          <View style={[styles.footer, styles.inline]} accessibilityRole="alert">
            <Text tone="secondary">{t("common.loadMoreError")}</Text>
            <Button kind="secondary" label={t("common.retry")} onPress={() => books.fetchNextPage()} />
          </View>
        ) : undefined
      }
    />
  );
}

const styles = StyleSheet.create((theme, runtime) => ({
  list: {
    flex: 1,
    backgroundColor: theme.colors.background.canvas,
  },
  content: {
    paddingHorizontal: theme.space.md,
    paddingTop: theme.space.md,
    paddingBottom: runtime.insets.bottom + theme.space.xl,
  },
  shelf: {
    gap: theme.space.md,
    paddingBottom: theme.space.lg,
  },
  inline: {
    gap: theme.space.sm,
    alignItems: "flex-start",
  },
  footer: {
    paddingVertical: theme.space.lg,
  },
}));
