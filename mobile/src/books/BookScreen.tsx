import { useRouter } from "expo-router";
import type { ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { ActivityIndicator, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Reviews } from "../reviews/Reviews";
import { bookLink } from "../share/links";
import { ShareButton } from "../share/ShareButton";
import { ShelveButton } from "../shelf/ShelveButton";
import { Button } from "../ui/Button";
import { Cover } from "../ui/Cover";
import { Icon } from "../ui/Icon";
import { ChipLink, TextLink } from "../ui/Links";
import { Page, ScrollPage } from "../ui/Page";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { useShowAfterDelay } from "../ui/useShowAfterDelay";
import { formatRating, languageName } from "./format";
import { NotFoundError, isOpenLibraryWork, useBook, useEditions, type BookDetails, type Edition } from "./queries";

export function BookScreen({ id }: { id: string }) {
  const { t } = useTranslation();
  const router = useRouter();
  const book = useBook(id);

  if (book.isPending) {
    return (
      <Page>
        <BookSkeleton importing={isOpenLibraryWork(id)} />
      </Page>
    );
  }
  if (book.isError) {
    return (
      <Page>
        {book.error instanceof NotFoundError ? (
          <StateMessage
            title={t("book.notFoundTitle")}
            body={t("book.notFoundBody")}
            action={<Button kind="secondary" label={t("common.searchBooks")} onPress={() => router.navigate("/search")} />}
          />
        ) : (
          <StateMessage
            tone="error"
            title={t("book.errorTitle")}
            body={t("book.errorBody")}
            action={<Button kind="secondary" label={t("common.retry")} onPress={() => book.refetch()} />}
          />
        )}
      </Page>
    );
  }
  return <BookPage book={book.data} />;
}

function BookPage({ book }: { book: BookDetails }) {
  const { t } = useTranslation();
  const title = book.title ?? "";
  const subjects = book.subjects ?? [];
  const genres = book.genres ?? [];

  return (
    <ScrollPage>
      <View style={styles.header}>
        <View style={styles.stage}>
          <Cover title={title} size="detail" uri={book.cover?.large ?? book.cover?.medium} />
        </View>
        <View style={styles.headline}>
          <Text variant="display" accessibilityRole="header">
            {title}
          </Text>
          {book.authors?.length ? (
            <View style={styles.authors}>
              {book.authors.map((author, index) => (
                <View key={author.id ?? `${index}-${author.name}`} style={styles.author}>
                  {author.id ? (
                    <TextLink label={author.name ?? ""} href={`/author/${author.id}`} />
                  ) : (
                    <Text variant="callout">{author.name}</Text>
                  )}
                  {index < (book.authors?.length ?? 0) - 1 ? <Text variant="callout">,</Text> : null}
                </View>
              ))}
            </View>
          ) : null}
          {book.firstPublishYear ? (
            <Text variant="footnote" tone="secondary">
              {t("book.firstPublished", { year: book.firstPublishYear })}
            </Text>
          ) : null}
        </View>
        <Rating rating={book.averageRating} reviewCount={book.reviewCount ?? 0} />
        {book.id ? <ShelveButton bookId={book.id} title={title} /> : null}
        {book.id ? (
          <View style={styles.share}>
            <ShareButton label={t("share.book")} url={bookLink(book.id)} />
          </View>
        ) : null}
      </View>

      {book.description ? <Text>{book.description}</Text> : null}

      {genres.length > 0 ? (
        <Section title={t("book.genres")}>
          <View style={styles.chips}>
            {genres.map((genre) => (
              <ChipLink key={genre} label={t(`genres.${genre}`)} href={`/genre/${genre}`} />
            ))}
          </View>
        </Section>
      ) : null}

      {subjects.length > 0 ? (
        <Section title={t("book.subjects")}>
          <Text tone="secondary">{subjects.join(" · ")}</Text>
        </Section>
      ) : null}

      {book.id ? <Reviews bookId={book.id} title={title} /> : null}

      {book.id ? <Editions bookId={book.id} /> : null}
    </ScrollPage>
  );
}

function Rating({ rating, reviewCount }: { rating: number | undefined; reviewCount: number }) {
  const { t, i18n } = useTranslation();
  const { theme } = useUnistyles();
  const formatted = formatRating(rating, reviewCount, i18n.language);

  if (!formatted) {
    return (
      <Text variant="callout" tone="secondary">
        {t("book.noReviews")}
      </Text>
    );
  }
  return (
    <View style={styles.rating} accessible accessibilityLabel={t("book.rating", { rating: formatted, count: reviewCount })}>
      <Icon name="star" size="small" color={theme.colors.text.primary} filled />
      <Text variant="label">{formatted}</Text>
      <Text variant="callout" tone="secondary">
        {t("book.reviews", { count: reviewCount })}
      </Text>
    </View>
  );
}

function Editions({ bookId }: { bookId: string }) {
  const { t } = useTranslation();
  const editions = useEditions(bookId);

  return (
    <Section title={t("book.editions")}>
      {editions.isPending ? (
        <EditionsLoading />
      ) : editions.isError && editions.items.length === 0 ? (
        <View style={styles.inlineError} accessibilityRole="alert">
          <Text tone="secondary">{t("book.editionsError")}</Text>
          <Button kind="secondary" label={t("common.retry")} onPress={() => editions.refetch()} />
        </View>
      ) : editions.items.length === 0 ? (
        <Text tone="secondary">{t("book.editionsEmpty")}</Text>
      ) : (
        <View>
          {editions.items.map((edition, index) => (
            <EditionRow key={edition.id ?? index} edition={edition} />
          ))}
          {editions.isFetchingNextPage ? (
            <EditionsLoading />
          ) : editions.isFetchNextPageError ? (
            <View style={styles.inlineError} accessibilityRole="alert">
              <Text tone="secondary">{t("book.editionsError")}</Text>
              <Button kind="secondary" label={t("common.retry")} onPress={() => editions.fetchNextPage()} />
            </View>
          ) : editions.hasNextPage ? (
            <View style={styles.more}>
              <Button kind="secondary" label={t("book.showMoreEditions")} onPress={editions.loadMore} />
            </View>
          ) : null}
        </View>
      )}
    </Section>
  );
}

function EditionsLoading() {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const visible = useShowAfterDelay();
  return visible ? (
    <ActivityIndicator color={theme.colors.text.secondary} accessibilityLabel={t("book.loadingEditions")} />
  ) : null;
}

function EditionRow({ edition }: { edition: Edition }) {
  const { t } = useTranslation();
  const details = [
    languageName(edition.language, t),
    edition.pageCount ? t("book.pages", { count: edition.pageCount }) : undefined,
    edition.isbn13 ? t("book.isbn", { isbn: edition.isbn13 }) : undefined,
  ]
    .filter(Boolean)
    .join(" · ");
  const heading = [edition.publisher ?? t("book.unknownPublisher"), edition.publishDate].filter(Boolean).join(", ");

  return (
    <View style={styles.edition}>
      <Text variant="callout">{heading}</Text>
      {details ? (
        <Text variant="footnote" tone="secondary">
          {details}
        </Text>
      ) : null}
    </View>
  );
}

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <View style={styles.section}>
      <Text variant="title3" accessibilityRole="header">
        {title}
      </Text>
      {children}
    </View>
  );
}

function BookSkeleton({ importing }: { importing: boolean }) {
  const { t } = useTranslation();
  const visible = useShowAfterDelay();
  if (!visible) {
    return null;
  }
  return (
    <View
      style={styles.skeleton}
      accessible
      accessibilityRole="progressbar"
      accessibilityLabel={importing ? t("book.importing") : t("book.loading")}
    >
      <View style={styles.skeletonCover} />
      <View style={[styles.skeletonLine, styles.skeletonTitle]} />
      <View style={[styles.skeletonLine, styles.skeletonByline]} />
      {importing ? <Text tone="secondary">{t("book.importing")}</Text> : null}
    </View>
  );
}

const styles = StyleSheet.create((theme) => ({
  header: {
    gap: theme.space.md,
  },
  stage: {
    alignItems: "center",
    marginHorizontal: -theme.space.md,
    marginTop: -theme.space.md,
    paddingVertical: theme.space.xl,
    backgroundColor: theme.colors.background.sunken,
  },
  headline: {
    gap: theme.space.xxs,
  },
  share: {
    alignItems: "flex-start",
  },
  authors: {
    flexDirection: "row",
    flexWrap: "wrap",
    alignItems: "center",
    columnGap: theme.space.xxs,
  },
  author: {
    flexDirection: "row",
    alignItems: "center",
  },
  rating: {
    flexDirection: "row",
    alignItems: "center",
    flexWrap: "wrap",
    gap: theme.space.xxs,
  },
  section: {
    gap: theme.space.sm,
  },
  chips: {
    flexDirection: "row",
    flexWrap: "wrap",
    gap: theme.space.xs,
  },
  edition: {
    gap: theme.space.xxs,
    paddingVertical: theme.space.sm,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: theme.colors.line.divider,
  },
  more: {
    paddingTop: theme.space.md,
  },
  inlineError: {
    gap: theme.space.sm,
    alignItems: "flex-start",
  },
  skeleton: {
    gap: theme.space.md,
    paddingTop: theme.space.md,
  },
  skeletonCover: {
    width: theme.size.cover.detail.width,
    aspectRatio: theme.size.coverAspect,
    borderRadius: theme.radius.cover,
    backgroundColor: theme.colors.background.sunken,
  },
  skeletonLine: {
    height: theme.space.md,
    borderRadius: theme.radius.chip,
    backgroundColor: theme.colors.background.sunken,
  },
  skeletonTitle: {
    width: "70%",
  },
  skeletonByline: {
    width: "45%",
  },
}));
