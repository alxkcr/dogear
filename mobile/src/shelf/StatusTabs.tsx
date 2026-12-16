import { useTranslation } from "react-i18next";
import { Pressable, ScrollView } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Icon } from "../ui/Icon";
import { Text } from "../ui/Text";
import { SHELF_STATUSES, type ShelfStatus } from "./queries";

type Props = {
  selected: ShelfStatus;
  counts: Record<ShelfStatus, number>;
  onSelect: (status: ShelfStatus) => void;
};

export function StatusTabs({ selected, counts, onSelect }: Props) {
  const { t } = useTranslation();
  return (
    <ScrollView
      horizontal
      showsHorizontalScrollIndicator={false}
      accessibilityRole="tablist"
      accessibilityLabel={t("shelf.statuses")}
      style={styles.scroll}
      contentContainerStyle={styles.tabs}
    >
      {SHELF_STATUSES.map((status) => (
        <StatusTab
          key={status}
          label={t(`shelving.status.${status}`)}
          count={counts[status]}
          selected={status === selected}
          onPress={() => onSelect(status)}
        />
      ))}
    </ScrollView>
  );
}

type TabProps = { label: string; count: number; selected: boolean; onPress: () => void };

function StatusTab({ label, count, selected, onPress }: TabProps) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  styles.useVariants({ selected });
  return (
    <Pressable
      accessibilityRole="tab"
      accessibilityLabel={t("shelf.tab", { status: label, count })}
      accessibilityState={{ selected }}
      onPress={onPress}
      style={({ pressed }) => [styles.tab, pressed && styles.pressed]}
    >
      {selected ? <Icon name="check" size="small" color={theme.colors.onFill.accent} /> : null}
      <Text variant="callout" style={styles.label}>
        {label}
      </Text>
      <Text variant="callout" style={styles.count}>
        {count}
      </Text>
    </Pressable>
  );
}

const styles = StyleSheet.create((theme) => ({
  pressed: {
    backgroundColor: theme.colors.background.sunken,
  },
  scroll: {
    flexGrow: 0,
  },
  tabs: {
    gap: theme.space.xs,
  },
  tab: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.xs,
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
  label: {
    variants: {
      selected: {
        true: { color: theme.colors.onFill.accent },
        false: { color: theme.colors.text.primary },
      },
    },
  },
  count: {
    variants: {
      selected: {
        true: { color: theme.colors.onFill.accent },
        false: { color: theme.colors.text.secondary },
      },
    },
  },
}));
