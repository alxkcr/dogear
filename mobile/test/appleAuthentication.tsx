import type { AppleAuthenticationButtonProps, AppleAuthenticationSignInOptions } from "expo-apple-authentication";
import { Pressable } from "react-native";

type Outcome =
  | { idToken: string; authorizationCode: string; givenName?: string; familyName?: string }
  | "cancel"
  | "fail";

const state: { available: boolean; outcome: Outcome; requests: AppleAuthenticationSignInOptions[] } = {
  available: true,
  outcome: "cancel",
  requests: [],
};

export const appleAccount = {
  unavailable() {
    state.available = false;
  },
  approves(credential: Exclude<Outcome, "cancel" | "fail">) {
    state.outcome = credential;
  },
  cancels() {
    state.outcome = "cancel";
  },
  fails() {
    state.outcome = "fail";
  },
  get requests() {
    return state.requests;
  },
  reset() {
    state.available = true;
    state.outcome = "cancel";
    state.requests = [];
  },
};

export enum AppleAuthenticationScope {
  FULL_NAME = 0,
  EMAIL = 1,
}

export enum AppleAuthenticationButtonType {
  SIGN_IN = 0,
  CONTINUE = 1,
  SIGN_UP = 2,
}

export enum AppleAuthenticationButtonStyle {
  WHITE = 0,
  WHITE_OUTLINE = 1,
  BLACK = 2,
}

const BUTTON_LABELS = {
  [AppleAuthenticationButtonType.SIGN_IN]: "Sign in with Apple",
  [AppleAuthenticationButtonType.CONTINUE]: "Continue with Apple",
  [AppleAuthenticationButtonType.SIGN_UP]: "Sign up with Apple",
};

export async function isAvailableAsync() {
  return state.available;
}

export async function signInAsync(options: AppleAuthenticationSignInOptions = {}) {
  state.requests.push(options);
  const { outcome } = state;
  if (outcome === "cancel") {
    throw Object.assign(new Error("The user canceled the authorization attempt"), { code: "ERR_REQUEST_CANCELED" });
  }
  if (outcome === "fail") {
    throw Object.assign(new Error("The authorization attempt failed"), { code: "ERR_REQUEST_FAILED" });
  }
  return {
    user: "apple-user",
    state: null,
    identityToken: outcome.idToken,
    authorizationCode: outcome.authorizationCode,
    email: null,
    realUserStatus: 1,
    fullName:
      outcome.givenName || outcome.familyName
        ? {
            namePrefix: null,
            givenName: outcome.givenName ?? null,
            middleName: null,
            familyName: outcome.familyName ?? null,
            nameSuffix: null,
            nickname: null,
          }
        : null,
  };
}

export function formatFullName(fullName: { givenName: string | null; familyName: string | null }) {
  return [fullName.givenName, fullName.familyName].filter(Boolean).join(" ");
}

export function AppleAuthenticationButton({ onPress, buttonType }: AppleAuthenticationButtonProps) {
  return <Pressable accessibilityRole="button" accessibilityLabel={BUTTON_LABELS[buttonType]} onPress={onPress} />;
}
