import { useRouter } from "expo-router";
import { useTranslation } from "react-i18next";
import { View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { GENRES } from "../search/filters";
import { Button } from "../ui/Button";
import { Page } from "../ui/Page";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { BookList } from "./BookList";
import { useGenreBooks, type Genre } from "./queries";

function isGenre(value: string): value is Genre {
  return (GENRES as readonly string[]).includes(value);
}

export function GenreScreen({ genre }: { genre: string }) {
  const { t } = useTranslation();
  const router = useRouter();

  if (!isGenre(genre)) {
    return (
      <Page>
        <StateMessage
          title={t("genre.notFoundTitle")}
          body={t("genre.notFoundBody")}
          action={<Button kind="secondary" label={t("common.searchBooks")} onPress={() => router.navigate("/search")} />}
        />
      </Page>
    );
  }
  return <GenreBooks genre={genre} />;
}

function GenreBooks({ genre }: { genre: Genre }) {
  const { t } = useTranslation();
  const router = useRouter();
  const books = useGenreBooks(genre);

  return (
    <BookList
      books={books}
      header={
        <View style={styles.header}>
          <Text variant="display" accessibilityRole="header">
            {t(`genres.${genre}`)}
          </Text>
          {books.isSuccess && books.total > 0 ? (
            <Text variant="callout" tone="secondary">
              {t("genre.count", { count: books.total })}
            </Text>
          ) : null}
        </View>
      }
      empty={
        <StateMessage
          title={t("genre.emptyTitle")}
          body={t("genre.emptyBody")}
          action={<Button kind="secondary" label={t("common.searchBooks")} onPress={() => router.navigate("/search")} />}
        />
      }
      errorText={t("genre.errorTitle")}
    />
  );
}

const styles = StyleSheet.create((theme) => ({
  header: {
    gap: theme.space.xxs,
    paddingBottom: theme.space.md,
  },
}));
