import { useState } from "react";
import { useTranslation } from "react-i18next";
import { FlatList, Modal, Pressable, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Icon } from "../ui/Icon";
import { Text } from "../ui/Text";
import { useReducedMotion } from "../ui/useReducedMotion";

export type Option<T extends string> = { value: T; label: string };

type Props<T extends string> = {
  label: string;
  anyLabel?: string;
  options: Option<T>[];
  value: T | undefined;
  onChange: (value: T | undefined) => void;
};

export function FilterChip<T extends string>({ label, anyLabel, options, value, onChange }: Props<T>) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const insets = useSafeAreaInsets();
  const reducedMotion = useReducedMotion();
  const [open, setOpen] = useState(false);
  const selected = options.find((option) => option.value === value);
  styles.useVariants({ selected: selected !== undefined });

  const choose = (next: T | undefined) => {
    setOpen(false);
    onChange(next);
  };

  return (
    <>
      <Pressable
        accessibilityRole="button"
        accessibilityLabel={selected ? `${label}: ${selected.label}` : label}
        accessibilityHint={t("search.filterHint")}
        onPress={() => setOpen(true)}
        style={styles.chip}
      >
        {selected ? <Icon name="check" size="small" color={theme.colors.onFill.accent} /> : null}
        <Text variant="callout" style={styles.chipLabel}>
          {selected?.label ?? label}
        </Text>
        <Icon name="down" size="small" color={selected ? theme.colors.onFill.accent : theme.colors.text.primary} />
      </Pressable>
      <Modal
        visible={open}
        transparent
        animationType={reducedMotion ? "fade" : "slide"}
        onRequestClose={() => setOpen(false)}
        statusBarTranslucent
        navigationBarTranslucent
      >
        <Pressable style={styles.scrim} onPress={() => setOpen(false)} accessible={false} importantForAccessibility="no" />
        <View style={[styles.sheet, { paddingBottom: insets.bottom + theme.space.md }]} accessibilityViewIsModal>
          <View style={styles.header}>
            <Text variant="title2" accessibilityRole="header" style={styles.heading}>
              {label}
            </Text>
            <Pressable
              accessibilityRole="button"
              accessibilityLabel={t("search.close")}
              onPress={() => setOpen(false)}
              style={styles.close}
            >
              <Icon name="close" color={theme.colors.text.primary} />
            </Pressable>
          </View>
          <FlatList
            data={anyLabel === undefined ? options : [{ value: undefined, label: anyLabel }, ...options]}
            keyExtractor={(option) => option.value ?? "any"}
            renderItem={({ item }) => {
              const isSelected = item.value === value;
              return (
                <Pressable
                  accessibilityRole="radio"
                  accessibilityState={{ checked: isSelected }}
                  onPress={() => choose(item.value)}
                  style={styles.option}
                >
                  <Text style={styles.optionLabel}>{item.label}</Text>
                  {isSelected ? <Icon name="check" color={theme.colors.text.accent} /> : null}
                </Pressable>
              );
            }}
          />
        </View>
      </Modal>
    </>
  );
}

const styles = StyleSheet.create((theme) => ({
  chip: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.xxs,
    minHeight: theme.size.control,
    paddingHorizontal: theme.space.md,
    borderRadius: theme.radius.pill,
    borderWidth: 1,
    variants: {
      selected: {
        true: {
          backgroundColor: theme.colors.fill.accent,
          borderColor: theme.colors.fill.accent,
        },
        false: {
          backgroundColor: theme.colors.background.surface,
          borderColor: theme.colors.line.control,
        },
      },
    },
  },
  chipLabel: {
    variants: {
      selected: {
        true: { color: theme.colors.onFill.accent },
        false: { color: theme.colors.text.primary },
      },
    },
  },
  scrim: {
    flex: 1,
    backgroundColor: theme.colors.overlay.scrim,
  },
  sheet: {
    maxHeight: "70%",
    paddingTop: theme.space.xs,
    paddingHorizontal: theme.space.lg,
    backgroundColor: theme.colors.background.raised,
    borderTopLeftRadius: theme.radius.sheet,
    borderTopRightRadius: theme.radius.sheet,
    boxShadow: theme.shadow.overlay,
  },
  header: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    paddingVertical: theme.space.xs,
  },
  heading: {
    flex: 1,
  },
  close: {
    minWidth: theme.size.control,
    minHeight: theme.size.control,
    alignItems: "center",
    justifyContent: "center",
  },
  option: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.md,
    minHeight: theme.size.control,
    paddingVertical: theme.space.xs,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: theme.colors.line.divider,
  },
  optionLabel: {
    flex: 1,
  },
}));
