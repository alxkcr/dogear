import { ActivityIndicator, Pressable } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Text } from "./Text";

type Props = {
  label: string;
  accessibilityLabel?: string;
  onPress: () => void;
  kind?: "primary" | "secondary" | "plain";
  busy?: boolean;
  stretch?: boolean;
};

export function Button({ label, accessibilityLabel, onPress, kind = "primary", busy = false, stretch = false }: Props) {
  const { theme } = useUnistyles();
  styles.useVariants({ kind, stretch });
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={accessibilityLabel ?? label}
      accessibilityState={{ busy }}
      onPress={busy ? undefined : onPress}
      style={styles.button}
    >
      {busy ? (
        <ActivityIndicator color={kind === "primary" ? theme.colors.onFill.accent : theme.colors.text.secondary} />
      ) : null}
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
    flexDirection: "row",
    gap: theme.space.xs,
    alignItems: "center",
    justifyContent: "center",
    alignSelf: "flex-start",
    variants: {
      kind: {
        primary: { backgroundColor: theme.colors.fill.accent, borderColor: theme.colors.fill.accent },
        secondary: { backgroundColor: "transparent", borderColor: theme.colors.line.control },
        plain: { backgroundColor: "transparent", borderColor: "transparent", paddingHorizontal: theme.space.none },
      },
      stretch: {
        true: { alignSelf: "stretch" },
      },
    },
  },
  label: {
    textAlign: "center",
    flexShrink: 1,
    variants: {
      kind: {
        primary: { color: theme.colors.onFill.accent },
        secondary: { color: theme.colors.text.primary },
        plain: { color: theme.colors.text.primary, textDecorationLine: "underline" },
      },
    },
  },
}));
