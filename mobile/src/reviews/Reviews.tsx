import { useRouter } from "expo-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { useSessionStatus } from "../auth/SessionProvider";
import { useRequireSignIn } from "../auth/useRequireSignIn";
import { Button } from "../ui/Button";
import { Text } from "../ui/Text";
import { Loading } from "./feedback";
import { Stars } from "./Stars";
import { useBookReviews, useOwnReview, type Review } from "./queries";

type Props = {
  bookId: string;
  title: string;
};

export function Reviews({ bookId, title }: Props) {
  const { t } = useTranslation();
  const router = useRouter();
  const requireSignIn = useRequireSignIn();
  const guest = useSessionStatus() !== "signedIn";
  const own = useOwnReview(bookId);
  const reviews = useBookReviews(bookId);
  const others = reviews.items.filter((review) => review.id !== own.data?.id);
  const edit = () => router.push({ pathname: "/review/[bookId]", params: { bookId } });

  return (
    <View style={styles.section}>
      <Text variant="title3" accessibilityRole="header">
        {t("reviews.title")}
      </Text>
      {own.isLoading ? (
        <Loading label={t("reviews.loading")} />
      ) : (
        <>
        {own.data ? (
          <OwnReview review={own.data} onEdit={edit} />
        ) : (
          <Button kind="secondary" label={t("reviews.write")} onPress={() => requireSignIn("review", title, edit)} />
        )}
        {guest ? (
          <Text tone="secondary">{t("reviews.guest")}</Text>
        ) : reviews.isPending ? (
          <Loading label={t("reviews.loading")} />
        ) : reviews.isError && reviews.items.length === 0 ? (
          <View style={styles.inlineError} accessibilityRole="alert">
            <Text tone="secondary">{t("reviews.error")}</Text>
            <Button kind="secondary" label={t("common.retry")} onPress={() => reviews.refetch()} />
          </View>
        ) : reviews.items.length === 0 && !own.data ? (
          <Text tone="secondary">{t("reviews.empty")}</Text>
        ) : (
          <View>
            {others.map((review, index) => (
              <ReviewRow key={review.id ?? index} review={review} title={title} />
            ))}
            {reviews.isFetchingNextPage ? (
              <Loading label={t("reviews.loading")} />
            ) : reviews.isFetchNextPageError ? (
              <View style={styles.inlineError} accessibilityRole="alert">
                <Text tone="secondary">{t("reviews.error")}</Text>
                <Button kind="secondary" label={t("common.retry")} onPress={() => reviews.fetchNextPage()} />
              </View>
            ) : reviews.hasNextPage ? (
              <View style={styles.more}>
                <Button kind="secondary" label={t("reviews.showMore")} onPress={reviews.loadMore} />
              </View>
            ) : null}
          </View>
        )}
        </>
      )}
    </View>
  );
}

function OwnReview({ review, onEdit }: { review: Review; onEdit: () => void }) {
  const { t } = useTranslation();
  return (
    <View style={styles.own}>
      <View style={styles.byline}>
        <Text variant="label">{t("reviews.yours")}</Text>
        <Stars rating={review.rating ?? 0} />
      </View>
      {review.text ? <Text>{review.text}</Text> : null}
      {review.spoiler ? (
        <Text variant="footnote" tone="secondary">
          {t("reviews.markedSpoiler")}
        </Text>
      ) : null}
      <Button kind="secondary" label={t("reviews.edit")} onPress={onEdit} />
    </View>
  );
}

function ReviewRow({ review, title }: { review: Review; title: string }) {
  const { t, i18n } = useTranslation();
  const router = useRouter();
  const requireSignIn = useRequireSignIn();
  const [revealed, setRevealed] = useState(false);
  const name = review.reviewer?.displayName ?? t("reviews.unnamed");
  const report = () => {
    if (review.id) {
      router.push({ pathname: "/report-review", params: { reviewId: review.id, reviewer: name } });
    }
  };

  return (
    <View style={styles.review}>
      <View style={styles.byline}>
        <Text variant="label">{name}</Text>
        <Stars rating={review.rating ?? 0} />
        {review.createdAt ? (
          <Text variant="footnote" tone="secondary">
            {new Intl.DateTimeFormat(i18n.language, { dateStyle: "medium" }).format(new Date(review.createdAt))}
          </Text>
        ) : null}
      </View>
      {!review.text ? null : review.spoiler && !revealed ? (
        <View style={styles.spoiler}>
          <Text tone="secondary">{t("reviews.spoilerHidden")}</Text>
          <Button
            kind="secondary"
            label={t("reviews.showSpoiler")}
            accessibilityLabel={t("reviews.showSpoilerBy", { name })}
            onPress={() => setRevealed(true)}
          />
        </View>
      ) : (
        <Text>{review.text}</Text>
      )}
      <Button
        kind="plain"
        label={t("reviews.report")}
        accessibilityLabel={t("reviews.reportBy", { name })}
        onPress={() => requireSignIn("report", title, report)}
      />
    </View>
  );
}

const styles = StyleSheet.create((theme) => ({
  section: {
    gap: theme.space.sm,
  },
  own: {
    gap: theme.space.xs,
    padding: theme.space.md,
    borderRadius: theme.radius.card,
    backgroundColor: theme.colors.background.raised,
  },
  byline: {
    flexDirection: "row",
    flexWrap: "wrap",
    alignItems: "center",
    columnGap: theme.space.xs,
    rowGap: theme.space.xxs,
  },
  review: {
    gap: theme.space.xs,
    paddingTop: theme.space.md,
    paddingBottom: theme.space.xs,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: theme.colors.line.divider,
  },
  spoiler: {
    gap: theme.space.xs,
    alignItems: "flex-start",
  },
  more: {
    paddingTop: theme.space.md,
  },
  inlineError: {
    gap: theme.space.sm,
    alignItems: "flex-start",
  },
}));
