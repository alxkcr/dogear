import { createDogearClient, type components } from "@dogear/api-client";
import * as SecureStore from "expo-secure-store";
import { apiUrl } from "../config";

export type SessionStatus = "restoring" | "signedIn" | "signedOut";

type Tokens = { accessToken: string; refreshToken: string };
type TokenResponse = components["schemas"]["TokenResponse"];

const STORAGE_KEY = "dogear.session";

const authApi = createDogearClient({ baseUrl: apiUrl, fetch: (input, init) => globalThis.fetch(input, init) });

let status: SessionStatus = "restoring";
let tokens: Tokens | null = null;
let renewal: Promise<string | null> | null = null;
let restoring: Promise<void> | null = null;
const listeners = new Set<() => void>();

function update(nextTokens: Tokens | null) {
  tokens = nextTokens;
  status = nextTokens ? "signedIn" : "signedOut";
  listeners.forEach((listener) => listener());
}

function parse(raw: string | null): Tokens | null {
  if (!raw) {
    return null;
  }
  try {
    const value = JSON.parse(raw) as Partial<Tokens>;
    return value.accessToken && value.refreshToken
      ? { accessToken: value.accessToken, refreshToken: value.refreshToken }
      : null;
  } catch {
    return null;
  }
}

async function forget() {
  await SecureStore.deleteItemAsync(STORAGE_KEY);
  update(null);
}

async function renew(refreshToken: string): Promise<string | null> {
  const { data, response } = await authApi.POST("/api/v1/auth/refresh", { body: { refreshToken } });
  if (tokens?.refreshToken !== refreshToken) {
    return tokens?.accessToken ?? null;
  }
  if (data?.accessToken && data.refreshToken) {
    await session.signIn(data);
    return data.accessToken;
  }
  if (response.status === 400 || response.status === 401) {
    await forget();
  }
  return null;
}

export const session = {
  subscribe(listener: () => void) {
    listeners.add(listener);
    return () => {
      listeners.delete(listener);
    };
  },

  status: () => status,

  accessToken: () => tokens?.accessToken ?? null,

  restore() {
    renewal = null;
    restoring = SecureStore.getItemAsync(STORAGE_KEY).then((raw) => update(parse(raw)));
    return restoring;
  },

  restored: () => restoring ?? Promise.resolve(),

  async signIn({ accessToken, refreshToken }: TokenResponse) {
    if (!accessToken || !refreshToken) {
      throw new Error("The token response has no tokens");
    }
    const next = { accessToken, refreshToken };
    await SecureStore.setItemAsync(STORAGE_KEY, JSON.stringify(next));
    update(next);
  },

  forget,

  async signOut() {
    const refreshToken = tokens?.refreshToken;
    await forget();
    if (refreshToken) {
      await authApi.POST("/api/v1/auth/logout", { body: { refreshToken } }).catch(() => undefined);
    }
  },

  renewAccessToken(rejected: string): Promise<string | null> {
    if (!tokens) {
      return Promise.resolve(null);
    }
    if (tokens.accessToken !== rejected) {
      return Promise.resolve(tokens.accessToken);
    }
    const refreshToken = tokens.refreshToken;
    renewal ??= renew(refreshToken).finally(() => {
      renewal = null;
    });
    return renewal;
  },
};
