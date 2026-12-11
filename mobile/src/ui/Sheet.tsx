import type { ReactNode } from "react";
import { KeyboardAvoidingView, Modal, Pressable, ScrollView, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Icon } from "./Icon";
import { Text } from "./Text";
import { useReducedMotion } from "./useReducedMotion";

type Props = {
  title: string;
  subtitle?: string;
  closeLabel: string;
  onClose: () => void;
  children: ReactNode;
};

export function Sheet({ title, subtitle, closeLabel, onClose, children }: Props) {
  const { theme } = useUnistyles();
  const insets = useSafeAreaInsets();
  const reducedMotion = useReducedMotion();

  return (
    <Modal
      visible
      transparent
      animationType={reducedMotion ? "fade" : "slide"}
      onRequestClose={onClose}
      statusBarTranslucent
      navigationBarTranslucent
    >
      <KeyboardAvoidingView behavior="padding" style={styles.layout}>
        <Pressable style={styles.scrim} onPress={onClose} accessible={false} importantForAccessibility="no" />
        <View style={[styles.sheet, { paddingBottom: insets.bottom + theme.space.md }]} accessibilityViewIsModal>
          <View style={styles.header}>
            <View style={styles.heading}>
              <Text variant="title2" accessibilityRole="header">
                {title}
              </Text>
              {subtitle ? (
                <Text variant="callout" tone="secondary">
                  {subtitle}
                </Text>
              ) : null}
            </View>
            <Pressable accessibilityRole="button" accessibilityLabel={closeLabel} onPress={onClose} style={({ pressed }) => [styles.close, pressed && styles.pressed]}>
              <Icon name="close" color={theme.colors.text.primary} />
            </Pressable>
          </View>
          <ScrollView keyboardShouldPersistTaps="handled" contentContainerStyle={styles.body}>
            {children}
          </ScrollView>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

const styles = StyleSheet.create((theme) => ({
  layout: {
    flex: 1,
  },
  scrim: {
    flex: 1,
    backgroundColor: theme.colors.overlay.scrim,
  },
  sheet: {
    maxHeight: "80%",
    paddingTop: theme.space.xs,
    paddingHorizontal: theme.space.lg,
    backgroundColor: theme.colors.background.raised,
    borderTopLeftRadius: theme.radius.sheet,
    borderTopRightRadius: theme.radius.sheet,
    boxShadow: theme.shadow.overlay,
  },
  header: {
    flexDirection: "row",
    alignItems: "flex-start",
    gap: theme.space.sm,
    paddingVertical: theme.space.xs,
  },
  heading: {
    flex: 1,
    gap: theme.space.xxs,
    paddingTop: theme.space.xs,
  },
  close: {
    minWidth: theme.size.control,
    minHeight: theme.size.control,
    alignItems: "center",
    justifyContent: "center",
    borderRadius: theme.radius.control,
  },
  pressed: {
    backgroundColor: theme.colors.background.sunken,
  },
  body: {
    gap: theme.space.sm,
    paddingTop: theme.space.xs,
    paddingBottom: theme.space.xs,
  },
}));
