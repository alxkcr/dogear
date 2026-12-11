import { useRouter } from "expo-router";
import { useTranslation } from "react-i18next";
import { View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { Button } from "../ui/Button";
import { ListSkeleton } from "../ui/ListSkeleton";
import { Page } from "../ui/Page";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { BookList } from "./BookList";
import { NotFoundError, useAuthor, useAuthorBooks, type Author } from "./queries";

export function AuthorScreen({ id }: { id: string }) {
  const { t } = useTranslation();
  const router = useRouter();
  const author = useAuthor(id);
  const books = useAuthorBooks(id, author.isSuccess);

  if (author.isPending) {
    return (
      <Page>
        <ListSkeleton label={t("author.loading")} />
      </Page>
    );
  }
  if (author.isError) {
    return (
      <Page>
        {author.error instanceof NotFoundError ? (
          <StateMessage
            title={t("author.notFoundTitle")}
            body={t("author.notFoundBody")}
            action={<Button kind="secondary" label={t("common.searchBooks")} onPress={() => router.navigate("/search")} />}
          />
        ) : (
          <StateMessage
            tone="error"
            title={t("author.errorTitle")}
            body={t("author.errorBody")}
            action={<Button kind="secondary" label={t("common.retry")} onPress={() => author.refetch()} />}
          />
        )}
      </Page>
    );
  }

  const name = author.data.name ?? "";
  return (
    <BookList
      books={books}
      header={<AuthorHeader author={author.data} />}
      empty={
        <StateMessage
          title={t("author.booksEmptyTitle", { name })}
          body={t("author.booksEmptyBody")}
          action={<Button kind="secondary" label={t("common.searchBooks")} onPress={() => router.navigate("/search")} />}
        />
      }
      errorText={t("author.booksError")}
    />
  );
}

function AuthorHeader({ author }: { author: Author }) {
  const { t } = useTranslation();
  const lifespan =
    author.birthDate && author.deathDate
      ? t("author.lived", { birth: author.birthDate, death: author.deathDate })
      : author.birthDate
        ? t("author.born", { date: author.birthDate })
        : undefined;

  return (
    <View style={styles.header}>
      <View style={styles.headline}>
        <Text variant="display" accessibilityRole="header">
          {author.name}
        </Text>
        {lifespan ? (
          <Text variant="callout" tone="secondary">
            {lifespan}
          </Text>
        ) : null}
      </View>
      {author.bio ? <Text>{author.bio}</Text> : null}
      <Text variant="title3" accessibilityRole="header">
        {t("author.books")}
      </Text>
    </View>
  );
}

const styles = StyleSheet.create((theme) => ({
  header: {
    gap: theme.space.lg,
    paddingBottom: theme.space.xs,
  },
  headline: {
    gap: theme.space.xxs,
  },
}));
