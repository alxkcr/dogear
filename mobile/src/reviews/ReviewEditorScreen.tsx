import { useRouter } from "expo-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, Alert, Pressable, Switch, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { useProfile } from "../auth/account";
import { useSessionStatus } from "../auth/SessionProvider";
import { useBook } from "../books/queries";
import { useShelfEntry, type ShelfStatus } from "../shelf/queries";
import { Button } from "../ui/Button";
import { Icon } from "../ui/Icon";
import { Notice } from "../ui/Notice";
import { Page, ScrollPage } from "../ui/Page";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { TextField } from "../ui/TextField";
import { StarInput } from "./Stars";
import { Loading, problemText } from "./feedback";
import { VerifyEmailFirst } from "./VerifyEmailFirst";
import { reviewProblem, useDeleteReview, useOwnReview, useSaveReview, type Review } from "./queries";

const MAX_TEXT_LENGTH = 10_000;
const STARTED: readonly ShelfStatus[] = ["READING", "READ", "DID_NOT_FINISH"];

export function ReviewEditorScreen({ bookId }: { bookId: string }) {
  const { t } = useTranslation();
  const router = useRouter();
  const status = useSessionStatus();
  const book = useBook(bookId);
  const profile = useProfile();
  const own = useOwnReview(bookId);
  const entry = useShelfEntry(bookId);
  const queries = [book, profile, own, entry];

  if (status === "signedOut") {
    return (
      <Page>
        <StateMessage
          title={t("reviews.write")}
          body={t("account.guestBody")}
          action={<Button label={t("auth.logIn")} onPress={() => router.push("/sign-in")} />}
        />
      </Page>
    );
  }
  if (queries.some((query) => query.isError)) {
    return (
      <Page>
        <StateMessage
          tone="error"
          title={t("reviews.editor.error")}
          body={t("book.errorBody")}
          action={
            <Button
              kind="secondary"
              label={t("common.retry")}
              onPress={() => queries.filter((query) => query.isError).forEach((query) => query.refetch())}
            />
          }
        />
      </Page>
    );
  }
  if (!book.data || !profile.data || own.data === undefined || entry.data === undefined) {
    return (
      <Page>
        <View style={styles.loading}>
          <Loading label={t("reviews.editor.loading")} />
        </View>
      </Page>
    );
  }
  if (profile.data.emailVerified === false) {
    return (
      <Page>
        <VerifyEmailFirst
          purpose="review"
          email={profile.data.email ?? ""}
          checking={profile.isFetching}
          onCheck={() => profile.refetch()}
        />
      </Page>
    );
  }
  const shelfStatus = entry.data?.status;
  if (!own.data && !(shelfStatus && STARTED.includes(shelfStatus))) {
    return (
      <Page>
        <StateMessage
          title={t("reviews.editor.notStartedTitle")}
          body={t("reviews.editor.notStartedBody")}
          action={<Button kind="secondary" label={t("reviews.reporting.back")} onPress={() => router.back()} />}
        />
      </Page>
    );
  }
  return <ReviewForm key={own.data?.id ?? "new"} bookId={bookId} title={book.data.title ?? ""} own={own.data} />;
}

function ReviewForm({ bookId, title, own }: { bookId: string; title: string; own: Review | null }) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const router = useRouter();
  const [rating, setRating] = useState(own?.rating);
  const [text, setText] = useState(own?.text ?? "");
  const [spoiler, setSpoiler] = useState(own?.spoiler ?? false);
  const [ratingMissing, setRatingMissing] = useState(false);
  const save = useSaveReview(bookId, Boolean(own));
  const remove = useDeleteReview(bookId);
  const failure = save.error ?? remove.error;

  const leave = (announcement: string) => {
    AccessibilityInfo.announceForAccessibility(announcement);
    router.back();
  };
  const submit = () => {
    if (!rating) {
      setRatingMissing(true);
      return;
    }
    const announcement = own ? t("reviews.editor.saved") : t("reviews.editor.posted");
    save.mutate({ rating, text, spoiler }, { onSuccess: () => leave(announcement) });
  };
  const confirmDelete = () =>
    Alert.alert(t("reviews.editor.deleteTitle", { title }), t("reviews.editor.deleteBody"), [
      { text: t("reviews.editor.keep"), style: "cancel" },
      {
        text: t("reviews.editor.delete"),
        style: "destructive",
        onPress: () => remove.mutate(undefined, { onSuccess: () => leave(t("reviews.editor.deleted")) }),
      },
    ]);

  return (
    <ScrollPage>
      <View style={styles.heading}>
        <Text variant="title2" accessibilityRole="header">
          {own ? t("reviews.edit") : t("reviews.write")}
        </Text>
        <Text tone="secondary">{title}</Text>
      </View>
      <View style={styles.form}>
        <View style={styles.field}>
          <Text variant="label" accessibilityElementsHidden importantForAccessibility="no">
            {t("reviews.editor.rating")}
          </Text>
          <StarInput
            value={rating}
            onChange={(next) => {
              setRating(next);
              setRatingMissing(false);
            }}
          />
          {ratingMissing ? (
            <View style={styles.message} accessibilityRole="alert">
              <Icon name="alert" size="small" color={theme.colors.text.error} />
              <Text variant="callout" tone="error" style={styles.grow}>
                {t("reviews.editor.ratingRequired")}
              </Text>
            </View>
          ) : null}
        </View>
        <TextField
          label={t("reviews.editor.text")}
          hint={t("reviews.editor.textHint")}
          value={text}
          onChangeText={setText}
          multiline
          textAlignVertical="top"
          maxLength={MAX_TEXT_LENGTH}
        />
        <Pressable
          accessibilityRole="switch"
          accessibilityLabel={t("reviews.editor.spoiler")}
          accessibilityHint={t("reviews.editor.spoilerHint")}
          accessibilityState={{ checked: spoiler }}
          onPress={() => setSpoiler(!spoiler)}
          style={styles.toggle}
        >
          <View style={styles.grow}>
            <Text variant="label">{t("reviews.editor.spoiler")}</Text>
            <Text variant="callout" tone="secondary">
              {t("reviews.editor.spoilerHint")}
            </Text>
          </View>
          <View pointerEvents="none" accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
            <Switch
              value={spoiler}
              trackColor={{ false: theme.colors.line.control, true: theme.colors.fill.accent }}
              thumbColor={theme.colors.background.raised}
            />
          </View>
        </Pressable>
      </View>
      <View style={styles.actions}>
        {failure ? <Notice tone="error" message={problemText(t, reviewProblem(failure))} /> : null}
        <Button
          stretch
          label={own ? t("reviews.editor.save") : t("reviews.editor.post")}
          busy={save.isPending}
          onPress={submit}
        />
        {own ? (
          <Button
            stretch
            kind="secondary"
            label={t("reviews.editor.delete")}
            busy={remove.isPending}
            onPress={confirmDelete}
          />
        ) : null}
      </View>
    </ScrollPage>
  );
}

const styles = StyleSheet.create((theme) => ({
  loading: {
    paddingVertical: theme.space.lg,
  },
  heading: {
    gap: theme.space.xxs,
  },
  form: {
    gap: theme.space.lg,
  },
  field: {
    gap: theme.space.xs,
  },
  message: {
    flexDirection: "row",
    gap: theme.space.xs,
    alignItems: "flex-start",
  },
  grow: {
    flex: 1,
  },
  toggle: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.md,
    minHeight: theme.size.control,
  },
  actions: {
    gap: theme.space.sm,
  },
}));
