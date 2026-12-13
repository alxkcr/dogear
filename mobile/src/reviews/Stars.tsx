import { useTranslation } from "react-i18next";
import { Pressable, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Icon } from "../ui/Icon";

const RATINGS = [1, 2, 3, 4, 5];

export function Stars({ rating }: { rating: number }) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  return (
    <View style={styles.stars} accessible accessibilityRole="image" accessibilityLabel={t("reviews.rated", { rating })}>
      {RATINGS.map((star) => (
        <Icon key={star} name="star" size="small" color={theme.colors.text.primary} filled={star <= rating} />
      ))}
    </View>
  );
}

type InputProps = {
  value: number | undefined;
  onChange: (rating: number) => void;
};

export function StarInput({ value, onChange }: InputProps) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  return (
    <View style={styles.input} accessibilityRole="radiogroup" accessibilityLabel={t("reviews.editor.rating")}>
      {RATINGS.map((star) => (
        <Pressable
          key={star}
          accessibilityRole="radio"
          accessibilityLabel={t("reviews.editor.rate", { count: star })}
          accessibilityState={{ checked: value === star }}
          onPress={() => onChange(star)}
          style={styles.choice}
        >
          <Icon name="star" color={theme.colors.text.primary} filled={value !== undefined && star <= value} />
        </Pressable>
      ))}
    </View>
  );
}

const styles = StyleSheet.create((theme) => ({
  stars: {
    flexDirection: "row",
  },
  input: {
    flexDirection: "row",
    flexWrap: "wrap",
  },
  choice: {
    width: theme.size.control,
    height: theme.size.control,
    alignItems: "center",
    justifyContent: "center",
  },
}));
