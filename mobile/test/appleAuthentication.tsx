import type { AppleAuthenticationButtonProps, AppleAuthenticationSignInOptions } from "expo-apple-authentication";
import { Pressable } from "react-native";

type Approval = { idToken: string; authorizationCode: string; givenName?: string; familyName?: string };

const state: { available: boolean; approval?: Approval; requests: AppleAuthenticationSignInOptions[] } = {
  available: true,
  requests: [],
};

export const appleAccount = {
  unavailable() {
    state.available = false;
  },
  approves(approval: Approval) {
    state.approval = approval;
  },
  get requests() {
    return state.requests;
  },
  reset() {
    state.available = true;
    state.approval = undefined;
    state.requests = [];
  },
};

export enum AppleAuthenticationScope {
  FULL_NAME = 0,
  EMAIL = 1,
}

export enum AppleAuthenticationButtonType {
  CONTINUE = 1,
}

export enum AppleAuthenticationButtonStyle {
  WHITE = 0,
  WHITE_OUTLINE = 1,
}

export async function isAvailableAsync() {
  return state.available;
}

export async function signInAsync(options: AppleAuthenticationSignInOptions = {}) {
  state.requests.push(options);
  const { approval } = state;
  if (!approval) {
    throw Object.assign(new Error("The user canceled the authorization attempt"), { code: "ERR_REQUEST_CANCELED" });
  }
  const { idToken, authorizationCode, givenName = null, familyName = null } = approval;
  return {
    identityToken: idToken,
    authorizationCode,
    fullName: givenName || familyName ? { givenName, familyName } : null,
  };
}

export function formatFullName(fullName: { givenName: string | null; familyName: string | null }) {
  return [fullName.givenName, fullName.familyName].filter(Boolean).join(" ");
}

export function AppleAuthenticationButton({ onPress, accessibilityState }: AppleAuthenticationButtonProps) {
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel="Continue with Apple"
      accessibilityState={accessibilityState}
      onPress={onPress}
    />
  );
}
