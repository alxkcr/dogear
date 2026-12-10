module.exports = {
  preset: "jest-expo",
  setupFiles: ["react-native-unistyles/mocks", "./test/setup-env.ts"],
  setupFilesAfterEnv: ["./test/setup.ts"],
  transformIgnorePatterns: [
    "node_modules/(?!((jest-)?react-native|@react-native(-community)?|expo(nent)?|@expo(nent)?/.*|@expo-google-fonts/.*|react-navigation|@react-navigation/.*|@sentry/react-native|react-native-svg|react-native-unistyles|@dogear)/)",
  ],
};
