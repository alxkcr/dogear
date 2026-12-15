import {
  GoogleSignin,
  isCancelledResponse,
  isErrorWithCode,
  statusCodes,
} from "@react-native-google-signin/google-signin";
import * as AppleAuthentication from "expo-apple-authentication";
import { CryptoDigestAlgorithm, digestStringAsync, getRandomBytes } from "expo-crypto";
import { Platform } from "react-native";
import { googleClientIds } from "../config";

export type Provider = "google" | "apple";

export type AppleCredential = {
  idToken: string;
  authorizationCode: string;
  nonce: string;
  name?: string;
};

export class ProviderFailure extends Error {
  constructor(readonly provider: Provider, cause: unknown) {
    super(`Signing in with ${provider} failed`, { cause });
  }
}

export type ProviderCredential =
  | { provider: "google"; body: { idToken: string } }
  | { provider: "apple"; body: AppleCredential };

export const PROVIDERS: readonly Provider[] = ["apple", "google"];

const PROVIDER_NAMES: Record<Provider, string> = { google: "Google", apple: "Apple" };

export function providerName(provider: Provider) {
  return PROVIDER_NAMES[provider];
}

export function providerOf(identity: { provider?: "GOOGLE" | "APPLE" }): Provider {
  return identity.provider === "APPLE" ? "apple" : "google";
}

const NONCE_BYTES = 32;
const APPLE_CANCELLED = "ERR_REQUEST_CANCELED";

export const googleConfigured =
  Boolean(googleClientIds.web) && (Platform.OS !== "ios" || Boolean(googleClientIds.ios));

let googleReady = false;

function configureGoogle() {
  if (!googleReady) {
    GoogleSignin.configure({ webClientId: googleClientIds.web, iosClientId: googleClientIds.ios });
    googleReady = true;
  }
}

async function googleIdToken(): Promise<string | null> {
  configureGoogle();
  try {
    if (Platform.OS === "android") {
      await GoogleSignin.hasPlayServices({ showPlayServicesUpdateDialog: true });
    }
    const response = await GoogleSignin.signIn();
    if (isCancelledResponse(response)) {
      return null;
    }
    if (!response.data.idToken) {
      throw new Error("Google returned no ID token");
    }
    return response.data.idToken;
  } catch (error) {
    if (isErrorWithCode(error) && (error.code === statusCodes.SIGN_IN_CANCELLED || error.code === statusCodes.IN_PROGRESS)) {
      return null;
    }
    throw new ProviderFailure("google", error);
  } finally {
    await GoogleSignin.signOut().catch(() => undefined);
  }
}

export async function appleAvailable() {
  return Platform.OS === "ios" && (await AppleAuthentication.isAvailableAsync());
}

function hex(bytes: Uint8Array) {
  return Array.from(bytes, (byte) => byte.toString(16).padStart(2, "0")).join("");
}

async function appleCredential(): Promise<AppleCredential | null> {
  const nonce = hex(getRandomBytes(NONCE_BYTES));
  try {
    const credential = await AppleAuthentication.signInAsync({
      requestedScopes: [AppleAuthentication.AppleAuthenticationScope.FULL_NAME, AppleAuthentication.AppleAuthenticationScope.EMAIL],
      nonce: await digestStringAsync(CryptoDigestAlgorithm.SHA256, nonce),
    });
    if (!credential.identityToken || !credential.authorizationCode) {
      throw new Error("Apple returned no ID token or authorization code");
    }
    const name = credential.fullName ? AppleAuthentication.formatFullName(credential.fullName).trim() : "";
    return {
      idToken: credential.identityToken,
      authorizationCode: credential.authorizationCode,
      nonce,
      ...(name ? { name } : {}),
    };
  } catch (error) {
    if ((error as { code?: unknown } | null)?.code === APPLE_CANCELLED) {
      return null;
    }
    throw new ProviderFailure("apple", error);
  }
}

export async function providerCredential(provider: Provider): Promise<ProviderCredential | null> {
  if (provider === "google") {
    const idToken = await googleIdToken();
    return idToken ? { provider, body: { idToken } } : null;
  }
  const body = await appleCredential();
  return body ? { provider, body } : null;
}
