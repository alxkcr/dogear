import { Tabs } from "expo-router";
import { useTranslation } from "react-i18next";
import { View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { Icon, type IconName } from "../../ui/Icon";

const TABS = ["reading", "search", "shelf", "discover", "profile"] as const satisfies readonly IconName[];

export const unstable_settings = { anchor: "search" };

export default function TabsLayout() {
  const { t } = useTranslation();
  const { theme } = useUnistyles();

  return (
    <Tabs
      backBehavior="initialRoute"
      screenOptions={{
        headerShown: false,
        tabBarActiveTintColor: theme.colors.text.accent,
        tabBarInactiveTintColor: theme.colors.text.secondary,
        tabBarStyle: styles.bar,
        tabBarLabelStyle: styles.label,
        tabBarAllowFontScaling: true,
      }}
    >
      {TABS.map((name) => (
        <Tabs.Screen
          key={name}
          name={name}
          options={{
            title: t(`tabs.${name}`),
            tabBarIcon: ({ color, focused }) => (
              <View style={[styles.icon, focused && styles.iconFocused]}>
                <Icon name={name} color={color} />
              </View>
            ),
          }}
        />
      ))}
    </Tabs>
  );
}

const styles = StyleSheet.create((theme) => ({
  bar: {
    backgroundColor: theme.colors.background.surface,
    borderTopColor: theme.colors.line.divider,
  },
  label: {
    fontFamily: theme.type.caption.fontFamily,
    fontSize: theme.type.caption.fontSize,
  },
  icon: {
    paddingHorizontal: theme.space.md,
    paddingVertical: theme.space.xxs,
    borderRadius: theme.radius.pill,
  },
  iconFocused: {
    backgroundColor: theme.colors.background.selected,
  },
}));
