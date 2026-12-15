import * as AppleAuthentication from "expo-apple-authentication";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { ActivityIndicator, Pressable, View } from "react-native";
import Svg, { Path } from "react-native-svg";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Text } from "../ui/Text";
import { appleAvailable, googleConfigured, type Provider } from "./providers";

type Props = {
  onPress: (provider: Provider) => void;
  busy: boolean;
};

export function useAppleAvailable() {
  const [available, setAvailable] = useState(false);
  useEffect(() => {
    let mounted = true;
    appleAvailable()
      .then((value) => mounted && setAvailable(value))
      .catch(() => undefined);
    return () => {
      mounted = false;
    };
  }, []);
  return available;
}

export function useProviders(): Provider[] {
  const apple = useAppleAvailable();
  return [...(apple ? (["apple"] as const) : []), ...(googleConfigured ? (["google"] as const) : [])];
}

export function ProviderButtons({ onPress, busy }: Props) {
  const { t } = useTranslation();
  const { theme, rt } = useUnistyles();
  const providers = useProviders();
  const press = (provider: Provider) => () => {
    if (!busy) {
      onPress(provider);
    }
  };

  if (providers.length === 0) {
    return null;
  }

  return (
    <View style={styles.buttons}>
      {providers.includes("apple") ? (
        <AppleAuthentication.AppleAuthenticationButton
          buttonType={AppleAuthentication.AppleAuthenticationButtonType.CONTINUE}
          buttonStyle={
            rt.themeName === "dark"
              ? AppleAuthentication.AppleAuthenticationButtonStyle.WHITE
              : AppleAuthentication.AppleAuthenticationButtonStyle.BLACK
          }
          cornerRadius={theme.radius.control}
          style={styles.apple}
          onPress={press("apple")}
        />
      ) : null}
      {providers.includes("google") ? (
        <Pressable
          accessibilityRole="button"
          accessibilityLabel={t("auth.continueWithGoogle")}
          onPress={press("google")}
          style={({ pressed }) => [styles.google, pressed && styles.pressed]}
        >
          <GoogleMark />
          <Text variant="label">{t("auth.continueWithGoogle")}</Text>
        </Pressable>
      ) : null}
      {busy ? (
        <ActivityIndicator color={theme.colors.text.secondary} accessibilityLabel={t("auth.signingIn")} />
      ) : null}
    </View>
  );
}

function GoogleMark() {
  const { theme } = useUnistyles();
  return (
    <Svg width={theme.size.icon.small} height={theme.size.icon.small} viewBox="0 0 48 48" accessible={false}>
      <Path
        fill="#EA4335"
        d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z"
      />
      <Path
        fill="#4285F4"
        d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z"
      />
      <Path
        fill="#FBBC05"
        d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"
      />
      <Path
        fill="#34A853"
        d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"
      />
    </Svg>
  );
}

const styles = StyleSheet.create((theme) => ({
  buttons: {
    gap: theme.space.sm,
  },
  apple: {
    height: theme.size.control,
  },
  google: {
    minHeight: theme.size.control,
    paddingHorizontal: theme.space.lg,
    paddingVertical: theme.space.xs,
    borderRadius: theme.radius.control,
    borderWidth: 1,
    borderColor: theme.colors.line.control,
    flexDirection: "row",
    gap: theme.space.sm,
    alignItems: "center",
    justifyContent: "center",
  },
  pressed: {
    backgroundColor: theme.colors.background.sunken,
  },
}));
