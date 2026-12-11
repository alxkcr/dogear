import { TextInput, View, type TextInputProps } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Icon } from "./Icon";
import { Text } from "./Text";

type Props = Omit<TextInputProps, "style"> & {
  label: string;
  hint?: string;
  error?: string;
};

export function TextField({ label, hint, error, ...input }: Props) {
  const { theme } = useUnistyles();
  styles.useVariants({ invalid: Boolean(error) });
  return (
    <View style={styles.field}>
      <Text variant="label" accessibilityElementsHidden importantForAccessibility="no">
        {label}
      </Text>
      <TextInput
        accessibilityLabel={label}
        accessibilityHint={error ?? hint}
        maxFontSizeMultiplier={theme.maxFontSizeMultiplier}
        placeholderTextColor={theme.colors.text.secondary}
        style={styles.input}
        {...input}
      />
      {error ? (
        <View style={styles.message} accessibilityRole="alert">
          <Icon name="alert" size="small" color={theme.colors.text.error} />
          <Text variant="callout" tone="error" style={styles.messageText}>
            {error}
          </Text>
        </View>
      ) : hint ? (
        <Text variant="callout" tone="secondary">
          {hint}
        </Text>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create((theme) => ({
  field: {
    gap: theme.space.xs,
  },
  input: {
    ...theme.type.body,
    color: theme.colors.text.primary,
    minHeight: theme.size.control,
    paddingHorizontal: theme.space.sm,
    paddingVertical: theme.space.sm,
    borderRadius: theme.radius.control,
    borderWidth: 1,
    backgroundColor: theme.colors.background.surface,
    variants: {
      invalid: {
        true: { borderColor: theme.colors.fill.error },
        false: { borderColor: theme.colors.line.control },
      },
    },
  },
  message: {
    flexDirection: "row",
    gap: theme.space.xs,
    alignItems: "flex-start",
  },
  messageText: {
    flex: 1,
  },
}));
