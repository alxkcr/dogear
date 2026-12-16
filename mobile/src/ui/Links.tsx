import { useTranslation } from "react-i18next";
import { useRouter, type Href } from "expo-router";
import { Linking, Pressable, type PressableProps } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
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
  const { theme } = useUnistyles();
  return (
    <LinkPressable
      href={href}
      accessibilityLabel={label}
      hitSlop={{ top: theme.space.sm, bottom: theme.space.sm }}
      style={styles.textLink}
    >
      {({ pressed }) => (
        <Text variant="callout" style={[styles.textLabel, pressed && styles.pressed]}>
          {label}
        </Text>
      )}
    </LinkPressable>
  );
}

export function ExternalLink({ label, url }: { label: string; url: string }) {
  const { t } = useTranslation();
  return (
    <Pressable
      accessibilityRole="link"
      accessibilityLabel={label}
      accessibilityHint={t("links.opensInBrowser")}
      onPress={() => Linking.openURL(url)}
      style={styles.externalLink}
    >
      {({ pressed }) => (
        <Text variant="callout" style={[styles.textLabel, pressed && styles.pressed]}>
          {label}
        </Text>
      )}
    </Pressable>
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
    paddingVertical: theme.space.xxs,
  },
  externalLink: {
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
    paddingHorizontal: theme.space.md,
    borderRadius: theme.radius.pill,
    borderWidth: 1,
    borderColor: theme.colors.line.control,
    backgroundColor: theme.colors.background.surface,
  },
  chipPressed: {
    backgroundColor: theme.colors.background.sunken,
  },
}));
