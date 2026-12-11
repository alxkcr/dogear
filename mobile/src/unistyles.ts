import { themes } from "@dogear/design-tokens";
import { StyleSheet } from "react-native-unistyles";

type AppThemes = typeof themes;

declare module "react-native-unistyles" {
  // eslint-disable-next-line @typescript-eslint/no-empty-object-type
  export interface UnistylesThemes extends AppThemes {}
}

StyleSheet.configure({ themes, settings: { adaptiveThemes: true } });
