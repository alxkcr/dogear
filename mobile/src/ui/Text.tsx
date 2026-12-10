import type { Theme } from "@dogear/design-tokens";
import { Text as NativeText, type TextProps } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";

type Variant = keyof Theme["type"];
type Tone = keyof Theme["colors"]["text"];

type Props = TextProps & {
  variant?: Variant;
  tone?: Tone;
};

export function Text({ variant = "body", tone = "primary", style, ...props }: Props) {
  const { theme } = useUnistyles();
  return (
    <NativeText
      maxFontSizeMultiplier={theme.maxFontSizeMultiplier}
      {...props}
      style={[styles.text(variant, tone), style]}
    />
  );
}

const styles = StyleSheet.create((theme) => ({
  text: (variant: Variant, tone: Tone) => ({
    ...theme.type[variant],
    color: theme.colors.text[tone],
  }),
}));
