import type { components } from "@dogear/api-client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "../api";
import { ProblemError, problemFromResponse } from "./problems";
import { providerCredential, type Provider } from "./providers";
import { session } from "./session";
import { useSessionStatus } from "./SessionProvider";

export type Profile = components["schemas"]["ProfileResponse"];
export type ProfileChanges = components["schemas"]["UpdateProfileRequest"];

type Result<T> = { data?: T; error?: unknown; response: Response };

function accepted<T>({ data, error, response }: Result<T>): T {
  if (!response.ok) {
    throw new ProblemError(problemFromResponse(response, error));
  }
  return data as T;
}

export async function logIn(email: string, password: string) {
  const tokens = accepted(await api.POST("/api/v1/auth/login", { body: { email, password } }));
  await session.signIn(tokens);
}

export async function signUp(displayName: string, email: string, password: string) {
  accepted(await api.POST("/api/v1/auth/register", { body: { displayName, email, password } }));
  try {
    await logIn(email, password);
  } catch (error) {
    if (error instanceof ProblemError && error.problem.form?.key === "invalidCredentials") {
      throw new ProblemError({ fields: {}, form: { key: "existingAccount" } });
    }
    throw error;
  }
}

export type ProviderSignIn = "cancelled" | "signedIn" | "newReader";

export async function continueWith(provider: Provider): Promise<ProviderSignIn> {
  const credential = await providerCredential(provider);
  if (!credential) {
    return "cancelled";
  }
  const tokens = accepted(
    await (credential.provider === "google"
      ? api.POST("/api/v1/auth/oauth/google", { body: credential.body })
      : api.POST("/api/v1/auth/oauth/apple", { body: credential.body })),
  );
  await session.signIn(tokens);
  const profile = await api.GET("/api/v1/me").catch(() => undefined);
  return profile?.data?.favoriteGenres?.length === 0 ? "newReader" : "signedIn";
}

export async function requestPasswordReset(email: string) {
  accepted(await api.POST("/api/v1/auth/password-reset", { body: { email } }));
}

export async function resetPassword(
  token: string,
  email: string,
  newPassword: string,
): Promise<"signedIn" | "changed" | "invalidLink"> {
  const result = await api.POST("/api/v1/auth/password-reset/confirm", { body: { token, newPassword } });
  const problem = result.error as { type?: string } | undefined;
  if (problem?.type?.endsWith("/invalid-reset-link")) {
    return "invalidLink";
  }
  accepted(result);
  return logIn(email, newPassword).then(
    () => "signedIn",
    () => "changed",
  );
}

export async function resendVerification(email: string) {
  accepted(await api.POST("/api/v1/auth/verify-email/resend", { body: { email } }));
}

export async function saveFavoriteGenres(favoriteGenres: NonNullable<Profile["favoriteGenres"]>) {
  return accepted(await api.PATCH("/api/v1/me", { body: { favoriteGenres } }));
}

export async function verifyEmail(token: string): Promise<"confirmed" | "invalidLink"> {
  const result = await api.POST("/api/v1/auth/verify-email", { body: { token } });
  if (result.response.status === 400) {
    return "invalidLink";
  }
  accepted(result);
  return "confirmed";
}

export const PROFILE_QUERY_KEY = ["me", "profile"] as const;

export function useProfile() {
  const status = useSessionStatus();
  return useQuery({
    queryKey: PROFILE_QUERY_KEY,
    enabled: status === "signedIn",
    queryFn: async ({ signal }) => {
      const { data, response } = await api.GET("/api/v1/me", { signal });
      if (!response.ok || !data) {
        throw new Error(`Request failed with ${response.status}`);
      }
      return data;
    },
  });
}

export function useUpdateProfile() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (changes: ProfileChanges) => accepted(await api.PATCH("/api/v1/me", { body: changes })),
    onSuccess: (profile) => queryClient.setQueryData(PROFILE_QUERY_KEY, profile),
  });
}

export async function changePassword(email: string, currentPassword: string, newPassword: string) {
  const result = await api.PUT("/api/v1/me/password", { body: { currentPassword, newPassword } });
  if (result.response.status === 403) {
    throw new ProblemError({ fields: { currentPassword: "currentPasswordWrong" } });
  }
  accepted(result);
  await logIn(email, newPassword).catch(() => undefined);
}

export async function deleteAccount() {
  accepted(await api.DELETE("/api/v1/me"));
  await session.forget();
}

export type Identity = components["schemas"]["IdentityResponse"];

export const IDENTITIES_QUERY_KEY = ["me", "identities"] as const;

export function useIdentities() {
  const status = useSessionStatus();
  return useQuery({
    queryKey: IDENTITIES_QUERY_KEY,
    enabled: status === "signedIn",
    queryFn: async ({ signal }) => {
      const { data, response } = await api.GET("/api/v1/me/identities", { signal });
      if (!response.ok || !data) {
        throw new Error(`Request failed with ${response.status}`);
      }
      return data;
    },
  });
}

export async function linkIdentity(provider: Provider): Promise<Identity | null> {
  const credential = await providerCredential(provider);
  if (!credential) {
    return null;
  }
  return accepted(
    await (credential.provider === "google"
      ? api.POST("/api/v1/me/identities/google", { body: credential.body })
      : api.POST("/api/v1/me/identities/apple", { body: credential.body })),
  );
}

export async function unlinkIdentity(id: string) {
  const result = await api.DELETE("/api/v1/me/identities/{id}", { params: { path: { id } } });
  if (!result.response.ok) {
    throw new ProblemError(problemFromResponse(result.response, result.error));
  }
}
