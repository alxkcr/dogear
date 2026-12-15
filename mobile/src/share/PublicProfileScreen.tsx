import { useTranslation } from "react-i18next";
import { ActivityIndicator, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { BookRow } from "../books/BookRow";
import { NotFoundError } from "../books/queries";
import { Button } from "../ui/Button";
import { Page, ScrollPage } from "../ui/Page";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { useShowAfterDelay } from "../ui/useShowAfterDelay";
import { profileLink } from "./links";
import { usePublicProfile, type PublicProfile } from "./queries";
import { ShareButton } from "./ShareButton";

const SHELF_ORDER = ["READING", "WANT_TO_READ", "READ", "DID_NOT_FINISH"] as const;

export function PublicProfileScreen({ id }: { id: string }) {
  const { t } = useTranslation();
  const profile = usePublicProfile(id);

  if (profile.isPending) {
    return (
      <Page>
        <Loading />
      </Page>
    );
  }
  if (profile.isError) {
    return (
      <Page>
        {profile.error instanceof NotFoundError ? (
          <StateMessage title={t("publicProfile.notFoundTitle")} body={t("publicProfile.notFoundBody")} />
        ) : (
          <StateMessage
            tone="error"
            title={t("publicProfile.errorTitle")}
            body={t("publicProfile.errorBody")}
            action={<Button kind="secondary" label={t("common.retry")} onPress={() => profile.refetch()} />}
          />
        )}
      </Page>
    );
  }
  return <PublicProfileContent id={id} profile={profile.data} />;
}

function PublicProfileContent({ id, profile }: { id: string; profile: PublicProfile }) {
  const { t } = useTranslation();
  const years = [...(profile.booksReadPerYear ?? [])].sort((a, b) => (b.year ?? 0) - (a.year ?? 0));
  const shelves = SHELF_ORDER.map((status) => ({
    status,
    books: (profile.shelves?.[status] ?? []).flatMap((entry) => (entry.book ? [entry.book] : [])),
  })).filter((shelf) => shelf.books.length > 0);

  return (
    <ScrollPage>
      <View style={styles.header}>
        <Text variant="title1" accessibilityRole="header">
          {profile.displayName}
        </Text>
        {years.length > 0 ? (
          <View>
            {years.map((year) => (
              <Text key={year.year} tone="secondary">
                {t("publicProfile.yearCount", { year: year.year, count: year.booksRead ?? 0 })}
              </Text>
            ))}
          </View>
        ) : null}
        <View style={styles.share}>
          <ShareButton label={t("share.profile")} url={profileLink(id)} />
        </View>
      </View>
      {shelves.length === 0 ? <Text tone="secondary">{t("publicProfile.empty")}</Text> : null}
      {shelves.map((shelf) => (
        <View key={shelf.status} style={styles.shelf}>
          <Text variant="title3" accessibilityRole="header">
            {t(`shelving.status.${shelf.status}`)}
          </Text>
          <View>
            {shelf.books.map((book, index) => (
              <BookRow key={book.id ?? index} book={book} />
            ))}
          </View>
        </View>
      ))}
    </ScrollPage>
  );
}

function Loading() {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const visible = useShowAfterDelay();
  return visible ? (
    <View style={styles.loading}>
      <ActivityIndicator color={theme.colors.text.secondary} accessibilityLabel={t("publicProfile.loading")} />
    </View>
  ) : null;
}

const styles = StyleSheet.create((theme) => ({
  header: {
    gap: theme.space.sm,
  },
  share: {
    alignItems: "flex-start",
  },
  shelf: {
    gap: theme.space.xs,
  },
  loading: {
    paddingTop: theme.space.xl,
  },
}));
