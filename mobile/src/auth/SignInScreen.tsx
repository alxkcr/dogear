import { useMutation } from "@tanstack/react-query";
import { useRouter } from "expo-router";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { Platform, Pressable, ScrollView, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Button } from "../ui/Button";
import { Icon } from "../ui/Icon";
import { Notice } from "../ui/Notice";
import { Text } from "../ui/Text";
import { TextField } from "../ui/TextField";
import { continueWith, logIn, signUp } from "./account";
import { emailProblem, fieldText, formText, problemFromError, type Field } from "./problems";
import { ProviderButtons } from "./ProviderButtons";
import { useProviders } from "./useProviders";
import type { Provider } from "./providers";
import { dropPendingAction, takePendingAction, type SignInReason } from "./useRequireSignIn";

export type SignInMode = "logIn" | "signUp";

type Props = {
  mode: SignInMode;
  reason?: SignInReason;
  title?: string;
};

const MIN_PASSWORD_LENGTH = 12;

export function SignInScreen({ mode: initialMode, reason, title }: Props) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const router = useRouter();
  const [mode, setMode] = useState(initialMode);
  const [displayName, setDisplayName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [touched, setTouched] = useState<ReadonlySet<Field>>(new Set());
  const signingUp = mode === "signUp";

  const providers = useProviders();

  useEffect(() => dropPendingAction, []);

  const finish = (newReader: boolean) => {
    const action = takePendingAction();
    if (newReader) {
      router.replace({ pathname: "/favorite-genres", params: action ? { after: "return" } : {} });
    } else {
      router.back();
    }
    action?.();
  };

  const submit = useMutation({
    mutationFn: () =>
      signingUp ? signUp(displayName.trim(), email.trim(), password) : logIn(email.trim(), password),
    onSuccess: () => finish(signingUp),
  });
  const problem = submit.error ? problemFromError(submit.error) : undefined;

  const viaProvider = useMutation({
    mutationFn: (provider: Provider) => continueWith(provider),
    onMutate: () => submit.reset(),
    onSuccess: (result) => {
      if (result !== "cancelled") {
        finish(result === "newReader");
      }
    },
  });
  const providerError = viaProvider.error
    ? formText(t, problemFromError(viaProvider.error).form, viaProvider.variables)
    : undefined;

  const localErrors: Partial<Record<Field, Parameters<typeof fieldText>[1]>> = {
    displayName: signingUp && !displayName.trim() ? "nameRequired" : undefined,
    email: emailProblem(email.trim()),
    password: !password
      ? "passwordRequired"
      : signingUp && [...password].length < MIN_PASSWORD_LENGTH
        ? "passwordTooShort"
        : undefined,
  };
  const errorFor = (field: Field) =>
    fieldText(t, (touched.has(field) && localErrors[field]) || problem?.fields[field]);
  const touch = (field: Field) => setTouched((current) => new Set(current).add(field));
  const edit = (setter: (value: string) => void) => (value: string) => {
    setter(value);
    submit.reset();
    viaProvider.reset();
  };

  const onSubmit = () => {
    const fields: Field[] = signingUp ? ["displayName", "email", "password"] : ["email", "password"];
    setTouched(new Set(fields));
    if (fields.every((field) => !localErrors[field])) {
      submit.mutate();
    }
  };

  const switchMode = () => {
    setMode(signingUp ? "logIn" : "signUp");
    setTouched(new Set());
    submit.reset();
  };

  const action = signingUp ? t("auth.createAccount") : t("auth.logIn");
  const formError = formText(t, problem?.form);

  return (
    <ScrollView
      style={styles.screen}
      contentContainerStyle={styles.content}
      keyboardShouldPersistTaps="handled"
      keyboardDismissMode="interactive"
    >
      <View style={styles.top}>
        <Pressable
          accessibilityRole="button"
          accessibilityLabel={t("auth.close")}
          onPress={() => router.back()}
          style={styles.close}
        >
          <Icon name="close" color={theme.colors.text.primary} />
        </Pressable>
      </View>
      <View style={styles.intro}>
        <Text variant="title1" accessibilityRole="header">
          {action}
        </Text>
        {reason && title ? <Text tone="secondary">{t(`auth.reason.${reason}`, { title })}</Text> : null}
      </View>
      {providers.length > 0 ? (
        <>
          <ProviderButtons onPress={(provider) => viaProvider.mutate(provider)} busy={viaProvider.isPending} />
          {providerError ? <Notice tone="error" message={providerError} /> : null}
          <View style={styles.or}>
            <View style={styles.rule} />
            <Text variant="callout" tone="secondary">
              {t("auth.or")}
            </Text>
            <View style={styles.rule} />
          </View>
        </>
      ) : null}
      <View style={styles.fields}>
        {signingUp ? (
          <TextField
            label={t("auth.name")}
            hint={t("auth.nameHint")}
            error={errorFor("displayName")}
            value={displayName}
            onChangeText={edit(setDisplayName)}
            onBlur={() => touch("displayName")}
            autoComplete="name"
            textContentType="nickname"
            returnKeyType="next"
            maxLength={50}
          />
        ) : null}
        <TextField
          label={t("auth.email")}
          error={errorFor("email")}
          value={email}
          onChangeText={edit(setEmail)}
          onBlur={() => touch("email")}
          autoCapitalize="none"
          autoCorrect={false}
          autoComplete="email"
          textContentType={signingUp ? "emailAddress" : "username"}
          keyboardType="email-address"
          returnKeyType="next"
        />
        <TextField
          label={t("auth.password")}
          hint={signingUp ? t("auth.passwordHint") : undefined}
          error={errorFor("password")}
          value={password}
          onChangeText={edit(setPassword)}
          onBlur={() => touch("password")}
          secureTextEntry
          autoCapitalize="none"
          autoCorrect={false}
          autoComplete={signingUp ? "new-password" : "current-password"}
          textContentType={signingUp ? "newPassword" : "password"}
          returnKeyType="go"
          onSubmitEditing={onSubmit}
        />
      </View>
      {formError ? <Notice tone="error" message={formError} /> : null}
      <View style={styles.actions}>
        <Button label={action} onPress={onSubmit} busy={submit.isPending} stretch />
        {signingUp ? null : (
          <Button kind="plain" label={t("auth.forgotPassword")} onPress={() => router.push("/forgot-password")} />
        )}
      </View>
      <View style={styles.switch}>
        <Text tone="secondary">{signingUp ? t("auth.haveAccount") : t("auth.newHere")}</Text>
        <Button
          kind="secondary"
          label={signingUp ? t("auth.logIn") : t("auth.createAccount")}
          onPress={switchMode}
          stretch
        />
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create((theme, runtime) => ({
  screen: {
    flex: 1,
    backgroundColor: theme.colors.background.canvas,
  },
  content: {
    paddingTop: (Platform.OS === "ios" ? 0 : runtime.insets.top) + theme.space.xs,
    paddingHorizontal: theme.space.md,
    paddingBottom: runtime.insets.bottom + theme.space.xl,
    gap: theme.space.lg,
  },
  top: {
    alignItems: "flex-end",
  },
  close: {
    minWidth: theme.size.control,
    minHeight: theme.size.control,
    alignItems: "center",
    justifyContent: "center",
  },
  intro: {
    gap: theme.space.xs,
  },
  or: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.sm,
  },
  rule: {
    flex: 1,
    height: StyleSheet.hairlineWidth,
    backgroundColor: theme.colors.line.divider,
  },
  fields: {
    gap: theme.space.md,
  },
  actions: {
    gap: theme.space.sm,
  },
  switch: {
    gap: theme.space.sm,
    paddingTop: theme.space.lg,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: theme.colors.line.divider,
  },
}));
