import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Platform, Pressable, ScrollView, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { PROFILE_QUERY_KEY, saveFavoriteGenres } from "../auth/account";
import type { Genre } from "../books/queries";
import { GENRES } from "../search/filters";
import { Button } from "../ui/Button";
import { Icon } from "../ui/Icon";
import { Notice } from "../ui/Notice";
import { Text } from "../ui/Text";

export function FavoriteGenresScreen({ returnAfterSaving }: { returnAfterSaving: boolean }) {
  const { t } = useTranslation();
  const router = useRouter();
  const queryClient = useQueryClient();
  const [picked, setPicked] = useState<ReadonlySet<Genre>>(new Set());
  const [nonePicked, setNonePicked] = useState(false);

  const close = () => {
    if (router.canGoBack()) {
      router.back();
    } else {
      router.replace("/");
    }
  };

  const save = useMutation({
    mutationFn: () => saveFavoriteGenres(GENRES.filter((genre) => picked.has(genre))),
    onSuccess: (profile) => {
      queryClient.setQueryData(PROFILE_QUERY_KEY, profile);
      queryClient.invalidateQueries({ queryKey: ["me", "recommendations"] });
      if (!router.canGoBack()) {
        router.replace("/discover");
        return;
      }
      router.back();
      if (!returnAfterSaving) {
        router.navigate("/discover");
      }
    },
  });

  const toggle = (genre: Genre) => {
    setNonePicked(false);
    save.reset();
    setPicked((current) => {
      const next = new Set(current);
      if (!next.delete(genre)) {
        next.add(genre);
      }
      return next;
    });
  };

  const onSave = () => {
    if (picked.size === 0) {
      setNonePicked(true);
      return;
    }
    save.mutate();
  };

  const problem = nonePicked ? t("onboarding.pickOne") : save.isError ? t("onboarding.saveError") : undefined;

  return (
    <View style={styles.screen}>
      <ScrollView contentContainerStyle={styles.content}>
        <View style={styles.intro}>
          <Text variant="title1" accessibilityRole="header">
            {t("onboarding.title")}
          </Text>
          <Text tone="secondary">{t("onboarding.body")}</Text>
        </View>
        <View style={styles.genres}>
          {GENRES.map((genre) => (
            <GenreChip
              key={genre}
              label={t(`genres.${genre}`)}
              picked={picked.has(genre)}
              onPress={() => toggle(genre)}
            />
          ))}
        </View>
      </ScrollView>
      <View style={styles.footer}>
        {problem ? <Notice tone="error" message={problem} /> : null}
        <Button label={t("onboarding.save")} onPress={onSave} busy={save.isPending} stretch />
        <Button kind="plain" label={t("onboarding.skip")} onPress={close} stretch />
      </View>
    </View>
  );
}

function GenreChip({ label, picked, onPress }: { label: string; picked: boolean; onPress: () => void }) {
  const { theme } = useUnistyles();
  styles.useVariants({ picked });
  return (
    <Pressable
      accessibilityRole="checkbox"
      accessibilityLabel={label}
      accessibilityState={{ checked: picked }}
      onPress={onPress}
      style={styles.chip}
    >
      {picked ? <Icon name="check" size="small" color={theme.colors.text.primary} /> : null}
      <Text variant="callout" style={styles.chipLabel}>
        {label}
      </Text>
    </Pressable>
  );
}

const styles = StyleSheet.create((theme, runtime) => ({
  screen: {
    flex: 1,
    backgroundColor: theme.colors.background.canvas,
  },
  content: {
    paddingTop: (Platform.OS === "ios" ? 0 : runtime.insets.top) + theme.space.xl,
    paddingHorizontal: theme.space.md,
    paddingBottom: theme.space.lg,
    gap: theme.space.lg,
  },
  intro: {
    gap: theme.space.xs,
  },
  genres: {
    flexDirection: "row",
    flexWrap: "wrap",
    gap: theme.space.sm,
  },
  chip: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.xxs,
    minHeight: theme.size.control,
    maxWidth: "100%",
    paddingHorizontal: theme.space.sm,
    paddingVertical: theme.space.xxs,
    borderRadius: theme.radius.chip,
    variants: {
      picked: {
        true: {
          backgroundColor: theme.colors.background.selected,
          borderColor: theme.colors.fill.accent,
          borderWidth: 2,
        },
        false: {
          borderColor: theme.colors.line.control,
          borderWidth: 1,
          margin: 1,
        },
      },
    },
  },
  chipLabel: {
    flexShrink: 1,
  },
  footer: {
    gap: theme.space.sm,
    paddingTop: theme.space.sm,
    paddingHorizontal: theme.space.md,
    paddingBottom: runtime.insets.bottom + theme.space.md,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: theme.colors.line.divider,
  },
}));
