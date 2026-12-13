import { useRouter } from "expo-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { useUpdateProfile, type Profile } from "../auth/account";
import { fieldText, formText, problemFromError } from "../auth/problems";
import { Button } from "../ui/Button";
import { Notice } from "../ui/Notice";
import { Text } from "../ui/Text";
import { TextField } from "../ui/TextField";
import { GenreChoices, type Genre } from "./GenreChoices";
import { LoadedProfile } from "./LoadedProfile";
import { SettingsPage } from "./SettingsPage";

export function EditProfileScreen() {
  const { t } = useTranslation();
  return (
    <LoadedProfile title={t("settings.editProfile")}>{(profile) => <Form profile={profile} />}</LoadedProfile>
  );
}

function Form({ profile }: { profile: Profile }) {
  const { t } = useTranslation();
  const router = useRouter();
  const [displayName, setDisplayName] = useState(profile.displayName ?? "");
  const [genres, setGenres] = useState<Genre[]>(profile.favoriteGenres ?? []);
  const [touched, setTouched] = useState(false);
  const save = useUpdateProfile();
  const problem = save.error ? problemFromError(save.error) : undefined;
  const name = displayName.trim();
  const formError = formText(t, problem?.form);

  const onSave = () => {
    setTouched(true);
    if (name) {
      save.mutate(
        { displayName: name, favoriteGenres: genres },
        {
          onSuccess: () => {
            AccessibilityInfo.announceForAccessibility(t("settings.profileSaved"));
            router.back();
          },
        },
      );
    }
  };

  return (
    <SettingsPage title={t("settings.editProfile")}>
      <TextField
        label={t("auth.name")}
        hint={t("auth.nameHint")}
        error={fieldText(t, (touched && !name ? "nameRequired" : undefined) || problem?.fields.displayName)}
        value={displayName}
        onChangeText={(value) => {
          setDisplayName(value);
          save.reset();
        }}
        onBlur={() => setTouched(true)}
        autoComplete="name"
        textContentType="nickname"
        maxLength={50}
      />
      <View style={styles.genres}>
        <View style={styles.heading}>
          <Text variant="label" accessibilityRole="header">
            {t("settings.favoriteGenres")}
          </Text>
          <Text variant="callout" tone="secondary">
            {t("settings.favoriteGenresHint")}
          </Text>
        </View>
        <GenreChoices selected={genres} onChange={setGenres} />
      </View>
      {formError ? <Notice tone="error" message={formError} /> : null}
      <Button label={t("settings.saveProfile")} onPress={onSave} busy={save.isPending} stretch />
    </SettingsPage>
  );
}

const styles = StyleSheet.create((theme) => ({
  genres: {
    gap: theme.space.sm,
  },
  heading: {
    gap: theme.space.xxs,
  },
}));
