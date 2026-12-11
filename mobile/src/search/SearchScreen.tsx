import { useRouter } from "expo-router";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, ActivityIndicator, FlatList, Pressable, TextInput, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Button } from "../ui/Button";
import { Icon } from "../ui/Icon";
import { Screen } from "../ui/Screen";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { FilterChip } from "./FilterChip";
import { GENRES, LANGUAGES, type BookLanguage } from "./filters";
import { BookRow } from "../books/BookRow";
import { ListSkeleton } from "../ui/ListSkeleton";
import { useBookSearch, type Genre } from "./useBookSearch";

export function SearchScreen() {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const router = useRouter();
  const [query, setQuery] = useState("");
  const [genre, setGenre] = useState<Genre>();
  const [language, setLanguage] = useState<BookLanguage>();
  const search = useBookSearch({ query, genre, language });
  const filtered = genre !== undefined || language !== undefined;
  const settled = search.enabled && search.isSuccess && !search.isPlaceholderData;

  useEffect(() => {
    if (settled) {
      AccessibilityInfo.announceForAccessibility(t("search.results", { count: search.total }));
    }
  }, [settled, search.total, t]);

  const clearFilters = () => {
    setGenre(undefined);
    setLanguage(undefined);
  };

  return (
    <Screen title={t("tabs.search")}>
      <View style={styles.field}>
        <Icon name="search" size="small" color={theme.colors.text.secondary} />
        <TextInput
          value={query}
          onChangeText={setQuery}
          accessibilityLabel={t("search.label")}
          placeholder={t("search.placeholder")}
          placeholderTextColor={theme.colors.text.secondary}
          maxFontSizeMultiplier={theme.maxFontSizeMultiplier}
          autoCorrect={false}
          autoCapitalize="none"
          returnKeyType="search"
          clearButtonMode="never"
          style={styles.input}
        />
        {query.length > 0 ? (
          <Pressable
            accessibilityRole="button"
            accessibilityLabel={t("search.clear")}
            onPress={() => setQuery("")}
            style={styles.iconButton}
          >
            <Icon name="close" size="small" color={theme.colors.text.secondary} />
          </Pressable>
        ) : null}
        <Pressable
          accessibilityRole="button"
          accessibilityLabel={t("search.scan")}
          onPress={() => router.navigate("/scan")}
          style={styles.iconButton}
        >
          <Icon name="barcode" color={theme.colors.text.primary} />
        </Pressable>
      </View>
      <View style={styles.filters}>
        <FilterChip
          label={t("search.genre")}
          anyLabel={t("search.anyGenre")}
          options={GENRES.map((value) => ({ value, label: t(`genres.${value}`) }))}
          value={genre}
          onChange={setGenre}
        />
        <FilterChip
          label={t("search.language")}
          anyLabel={t("search.anyLanguage")}
          options={LANGUAGES.map((value) => ({ value, label: t(`languages.${value}`) }))}
          value={language}
          onChange={setLanguage}
        />
      </View>
      <Results search={search} filtered={filtered} onClearFilters={clearFilters} />
    </Screen>
  );
}

type ResultsProps = {
  search: ReturnType<typeof useBookSearch>;
  filtered: boolean;
  onClearFilters: () => void;
};

function Results({ search, filtered, onClearFilters }: ResultsProps) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();

  if (!search.enabled) {
    return <StateMessage title={t("search.idleTitle")} body={t("search.idleBody")} />;
  }
  if (search.isPending) {
    return <ListSkeleton label={t("search.loading")} />;
  }
  if (search.isError && search.results.length === 0) {
    return (
      <StateMessage
        tone="error"
        title={t("search.errorTitle")}
        body={t("search.errorBody")}
        action={<Button kind="secondary" label={t("common.retry")} onPress={() => search.refetch()} />}
      />
    );
  }
  if (search.results.length === 0 && !search.isPlaceholderData) {
    return filtered ? (
      <StateMessage
        title={search.query ? t("search.emptyTitle", { query: search.query }) : t("search.emptyFilteredTitle")}
        body={t("search.emptyFilteredBody")}
        action={<Button kind="secondary" label={t("search.clearFilters")} onPress={onClearFilters} />}
      />
    ) : (
      <StateMessage title={t("search.emptyTitle", { query: search.query })} body={t("search.emptyBody")} />
    );
  }

  return (
    <FlatList
      data={search.results}
      keyExtractor={(book, index) => book.id ?? book.openLibraryKey ?? String(index)}
      renderItem={({ item }) => <BookRow book={item} />}
      keyboardDismissMode="on-drag"
      keyboardShouldPersistTaps="handled"
      onEndReachedThreshold={0.5}
      onEndReached={() => {
        if (search.hasNextPage && !search.isFetchingNextPage && !search.isFetchNextPageError) {
          search.fetchNextPage();
        }
      }}
      ListFooterComponent={
        search.isFetchingNextPage ? (
          <View style={styles.footer}>
            <ActivityIndicator color={theme.colors.text.secondary} accessibilityLabel={t("search.loading")} />
          </View>
        ) : search.isFetchNextPageError ? (
          <View style={styles.footer}>
            <Text tone="secondary">{t("common.loadMoreError")}</Text>
            <Button kind="secondary" label={t("common.retry")} onPress={() => search.fetchNextPage()} />
          </View>
        ) : undefined
      }
    />
  );
}

const styles = StyleSheet.create((theme) => ({
  field: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.xs,
    minHeight: theme.size.control,
    paddingLeft: theme.space.md,
    borderWidth: 1,
    borderColor: theme.colors.line.control,
    borderRadius: theme.radius.control,
    backgroundColor: theme.colors.background.surface,
  },
  input: {
    flex: 1,
    ...theme.type.body,
    color: theme.colors.text.primary,
    paddingVertical: theme.space.sm,
  },
  iconButton: {
    minWidth: theme.size.control,
    minHeight: theme.size.control,
    alignItems: "center",
    justifyContent: "center",
  },
  filters: {
    flexDirection: "row",
    flexWrap: "wrap",
    gap: theme.space.xs,
  },
  footer: {
    gap: theme.space.sm,
    paddingVertical: theme.space.lg,
    alignItems: "flex-start",
  },
}));
