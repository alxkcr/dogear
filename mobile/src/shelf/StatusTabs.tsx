import { useTranslation } from "react-i18next";
import { Pressable, View } from "react-native";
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
    <View accessibilityRole="tablist" accessibilityLabel={t("shelf.statuses")} style={styles.tabs}>
      {SHELF_STATUSES.map((status) => (
        <StatusTab
          key={status}
          label={t(`shelving.status.${status}`)}
          count={counts[status]}
          selected={status === selected}
          onPress={() => onSelect(status)}
        />
      ))}
    </View>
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
      {selected ? <Icon name="check" size="small" color={theme.colors.text.primary} /> : null}
      <Text variant="callout">{label}</Text>
      <Text variant="callout" tone="secondary">
        {count}
      </Text>
    </Pressable>
  );
}

const styles = StyleSheet.create((theme) => ({
  pressed: {
    backgroundColor: theme.colors.background.sunken,
  },
  tabs: {
    flexDirection: "row",
    flexWrap: "wrap",
    gap: theme.space.xs,
  },
  tab: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.xs,
    minHeight: theme.size.control,
    paddingHorizontal: theme.space.sm,
    borderRadius: theme.radius.chip,
    variants: {
      selected: {
        true: {
          backgroundColor: theme.colors.background.selected,
          borderColor: theme.colors.fill.accent,
          borderWidth: 2,
        },
        false: {
          borderColor: theme.colors.line.control,
          borderWidth: 1,
        },
      },
    },
  },
}));
