import { Pressable } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { Text } from "./Text";

type Props = {
  label: string;
  onPress: () => void;
  kind?: "primary" | "secondary";
};

export function Button({ label, onPress, kind = "primary" }: Props) {
  styles.useVariants({ kind });
  return (
    <Pressable accessibilityRole="button" onPress={onPress} style={styles.button}>
      <Text variant="label" style={styles.label}>
        {label}
      </Text>
    </Pressable>
  );
}

const styles = StyleSheet.create((theme) => ({
  button: {
    minHeight: theme.size.control,
    paddingHorizontal: theme.space.lg,
    paddingVertical: theme.space.xs,
    borderRadius: theme.radius.control,
    borderWidth: 1,
    alignItems: "center",
    justifyContent: "center",
    alignSelf: "flex-start",
    variants: {
      kind: {
        primary: { backgroundColor: theme.colors.fill.accent, borderColor: theme.colors.fill.accent },
        secondary: { backgroundColor: "transparent", borderColor: theme.colors.line.control },
      },
    },
  },
  label: {
    textAlign: "center",
    variants: {
      kind: {
        primary: { color: theme.colors.onFill.accent },
        secondary: { color: theme.colors.text.primary },
      },
    },
  },
}));
