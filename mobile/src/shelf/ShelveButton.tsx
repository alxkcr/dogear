import { useEffect } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { useRequireSignIn } from "../auth/useRequireSignIn";
import { Button } from "../ui/Button";
import { Icon } from "../ui/Icon";
import { Notice } from "../ui/Notice";
import { Text } from "../ui/Text";
import { useShelfEntry, useShelve } from "./queries";

type Props = {
  bookId: string;
  title: string;
};

export function ShelveButton({ bookId, title }: Props) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const requireSignIn = useRequireSignIn();
  const entry = useShelfEntry(bookId);
  const shelve = useShelve(bookId);
  const shelfStatus = entry.data?.status;
  const onShelf = shelfStatus ? t("shelving.onShelf", { status: t(`shelving.status.${shelfStatus}`) }) : undefined;

  useEffect(() => {
    if (shelve.isSuccess && onShelf) {
      AccessibilityInfo.announceForAccessibility(onShelf);
    }
  }, [shelve.isSuccess, onShelf]);

  if (onShelf) {
    return (
      <View style={styles.onShelf}>
        <Icon name="check" size="small" color={theme.colors.text.primary} />
        <Text variant="label">{onShelf}</Text>
      </View>
    );
  }

  return (
    <View style={styles.actions}>
      <Button
        label={t("shelving.wantToRead")}
        busy={shelve.isPending}
        onPress={() => requireSignIn("shelve", title, () => shelve.mutate("WANT_TO_READ"))}
      />
      {shelve.isError ? <Notice tone="error" message={t("shelving.error")} /> : null}
    </View>
  );
}

const styles = StyleSheet.create((theme) => ({
  actions: {
    gap: theme.space.sm,
  },
  onShelf: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.xs,
    minHeight: theme.size.control,
  },
}));
