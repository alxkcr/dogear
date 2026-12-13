import { useTranslation } from "react-i18next";
import { Pressable, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { GENRES } from "../search/filters";
import { Icon } from "../ui/Icon";
import { Text } from "../ui/Text";

export type Genre = (typeof GENRES)[number];

type Props = {
  selected: readonly Genre[];
  onChange: (selected: Genre[]) => void;
};

export function GenreChoices({ selected, onChange }: Props) {
  const { t } = useTranslation();
  const toggle = (genre: Genre) =>
    onChange(GENRES.filter((candidate) => selected.includes(candidate) !== (candidate === genre)));
  return (
    <View style={styles.choices}>
      {GENRES.map((genre) => (
        <Choice
          key={genre}
          label={t(`genres.${genre}`)}
          checked={selected.includes(genre)}
          onPress={() => toggle(genre)}
        />
      ))}
    </View>
  );
}

function Choice({ label, checked, onPress }: { label: string; checked: boolean; onPress: () => void }) {
  const { theme } = useUnistyles();
  styles.useVariants({ checked });
  return (
    <Pressable
      accessibilityRole="checkbox"
      accessibilityLabel={label}
      accessibilityState={{ checked }}
      onPress={onPress}
      style={styles.choice}
    >
      {checked ? <Icon name="check" size="small" color={theme.colors.text.primary} /> : null}
      <Text variant="callout" style={styles.label}>
        {label}
      </Text>
    </Pressable>
  );
}

const styles = StyleSheet.create((theme) => ({
  choices: {
    flexDirection: "row",
    flexWrap: "wrap",
    gap: theme.space.xs,
  },
  choice: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.xxs,
    minHeight: theme.size.control,
    maxWidth: "100%",
    paddingHorizontal: theme.space.sm,
    paddingVertical: theme.space.xs,
    borderRadius: theme.radius.chip,
    variants: {
      checked: {
        true: {
          backgroundColor: theme.colors.background.selected,
          borderColor: theme.colors.fill.accent,
          borderWidth: 2,
        },
        false: { borderColor: theme.colors.line.control, borderWidth: 1 },
      },
    },
  },
  label: {
    flexShrink: 1,
  },
}));
