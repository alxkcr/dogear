const preset = require("jest-expo/jest-preset");

module.exports = {
  preset: "jest-expo",
  testEnvironment: "./test/environment.js",
  testTimeout: 30_000,
  transform: { ...preset.transform, "\\.mjs$": preset.transform["\\.[jt]sx?$"] },
  setupFiles: ["react-native-unistyles/mocks", "./test/setup-env.ts"],
  setupFilesAfterEnv: ["./test/setup.ts"],
  transformIgnorePatterns: [
    "/node_modules/(?!(.pnpm|react-native|@react-native|@react-native-community|expo|@expo|@expo-google-fonts|react-navigation|@react-navigation|@sentry|native-base|standard-navigation|@dogear|msw|@msw|@mswjs|cookie|headers-polyfill|rettime|until-async|@open-draft|strict-event-emitter))",
    ...preset.transformIgnorePatterns.slice(1),
  ],
};
