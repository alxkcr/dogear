import { useRouter, type Href } from "expo-router";
import { Pressable, type PressableProps } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { Text } from "./Text";

export function LinkPressable({ href, ...props }: PressableProps & { href: Href }) {
  const router = useRouter();
  return <Pressable accessibilityRole="link" onPress={() => router.push(href)} {...props} />;
}

type Props = {
  label: string;
  href: Href;
};

export function TextLink({ label, href }: Props) {
  return (
    <LinkPressable href={href} accessibilityLabel={label} style={styles.textLink}>
      {({ pressed }) => (
        <Text variant="callout" style={[styles.textLabel, pressed && styles.pressed]}>
          {label}
        </Text>
      )}
    </LinkPressable>
  );
}

export function ChipLink({ label, href }: Props) {
  return (
    <LinkPressable
      href={href}
      accessibilityLabel={label}
      style={({ pressed }) => [styles.chip, pressed && styles.chipPressed]}
    >
      <Text variant="callout">{label}</Text>
    </LinkPressable>
  );
}

const styles = StyleSheet.create((theme) => ({
  textLink: {
    minHeight: theme.size.control,
    justifyContent: "center",
  },
  textLabel: {
    textDecorationLine: "underline",
  },
  pressed: {
    color: theme.colors.text.secondary,
  },
  chip: {
    minHeight: theme.size.control,
    justifyContent: "center",
    paddingHorizontal: theme.space.sm,
    borderRadius: theme.radius.chip,
    borderWidth: 1,
    borderColor: theme.colors.line.control,
  },
  chipPressed: {
    backgroundColor: theme.colors.background.sunken,
  },
}));
