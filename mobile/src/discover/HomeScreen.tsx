import { useRouter } from "expo-router";
import { useState, type ReactElement, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { useSessionStatus } from "../auth/SessionProvider";
import { BookList } from "../books/BookList";
import type { RowBook } from "../books/BookRow";
import { useGenreBooks, type Genre, type PagedList } from "../books/queries";
import { ReadingSection } from "../reading/ReadingSection";
import { FilterChip } from "../search/FilterChip";
import { GENRES } from "../search/filters";
import { Button } from "../ui/Button";
import { Notice } from "../ui/Notice";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { useRecommendations } from "./queries";

export function HomeScreen() {
  const status = useSessionStatus();
  return status === "signedOut" ? <GenreBooks /> : <Recommendations signedIn={status === "signedIn"} />;
}

function Recommendations({ signedIn }: { signedIn: boolean }) {
  const { t } = useTranslation();
  const router = useRouter();
  const [genre, setGenre] = useState<Genre>();
  const books = useRecommendations(genre, signedIn);

  return (
    <Home
      books={books}
      reading={signedIn ? <ReadingSection /> : undefined}
      listTitle={t("home.recommendedTitle")}
      filter={<GenreFilter genre={genre} onChange={setGenre} anyLabel={t("search.anyGenre")} />}
      empty={
        genre ? (
          <StateMessage
            title={t("discover.emptyGenreTitle")}
            body={t("discover.emptyGenreBody")}
            action={<Button kind="secondary" label={t("discover.showAllGenres")} onPress={() => setGenre(undefined)} />}
          />
        ) : (
          <StateMessage
            title={t("discover.emptyTitle")}
            body={t("discover.emptyBody")}
            action={<Button label={t("common.searchBooks")} onPress={() => router.navigate("/search")} />}
          />
        )
      }
      errorText={t("discover.errorTitle")}
    />
  );
}

function GenreBooks() {
  const { t } = useTranslation();
  const router = useRouter();
  const [genre, setGenre] = useState<Genre>(GENRES[0]);
  const books = useGenreBooks(genre);

  return (
    <Home
      books={books}
      listTitle={t("home.topRatedTitle")}
      invite={
        <Notice
          message={t("discover.guestInvite")}
          action={<Button kind="secondary" label={t("auth.logIn")} onPress={() => router.push("/sign-in")} />}
        />
      }
      filter={<GenreFilter genre={genre} onChange={(next) => setGenre(next ?? GENRES[0])} />}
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

type FilterProps = {
  genre: Genre | undefined;
  onChange: (genre: Genre | undefined) => void;
  anyLabel?: string;
};

function GenreFilter({ genre, onChange, anyLabel }: FilterProps) {
  const { t } = useTranslation();
  return (
    <FilterChip
      label={t("search.genre")}
      anyLabel={anyLabel}
      options={GENRES.map((value) => ({ value, label: t(`genres.${value}`) }))}
      value={genre}
      onChange={onChange}
    />
  );
}

type HomeProps = {
  books: PagedList<RowBook>;
  listTitle: string;
  filter: ReactNode;
  invite?: ReactNode;
  reading?: ReactNode;
  empty: ReactElement;
  errorText: string;
};

function Home({ books, listTitle, filter, invite, reading, empty, errorText }: HomeProps) {
  const { t } = useTranslation();
  return (
    <View style={styles.screen}>
      <BookList
        books={books}
        header={
          <View style={styles.header}>
            <Text variant="display" accessibilityRole="header">
              {t("tabs.home")}
            </Text>
            {invite}
            {reading}
            <View style={styles.listHeading}>
              <Text variant="title2" accessibilityRole="header">
                {listTitle}
              </Text>
              <View style={styles.filters}>{filter}</View>
            </View>
          </View>
        }
        empty={empty}
        errorText={errorText}
        layout="grid"
      />
    </View>
  );
}

const styles = StyleSheet.create((theme, runtime) => ({
  screen: {
    flex: 1,
    paddingTop: runtime.insets.top,
    backgroundColor: theme.colors.background.canvas,
  },
  header: {
    gap: theme.space.lg,
    paddingBottom: theme.space.md,
  },
  listHeading: {
    gap: theme.space.sm,
  },
  filters: {
    flexDirection: "row",
  },
}));
