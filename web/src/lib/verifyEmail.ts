import { createDogearClient } from "@dogear/api-client";
import { apiBaseUrl } from "./config";

export type VerificationView =
  | { state: "ask"; token: string }
  | { state: "confirmed" }
  | { state: "invalid" }
  | { state: "unavailable"; token: string };

export type VerificationOutcome = { redirect: string } | { view: VerificationView; status: number };

const API_TIMEOUT_MS = 5_000;
const CONFIRMED = "confirmed";

export async function verification(request: Request, url: URL): Promise<VerificationOutcome> {
  if (request.method === "POST") {
    const token = (await request.formData()).get("token");
    if (typeof token !== "string" || !token) {
      return invalid();
    }
    return redeem(token, url);
  }
  if (url.searchParams.has(CONFIRMED)) {
    return { view: { state: "confirmed" }, status: 200 };
  }
  const token = url.searchParams.get("token");
  return token ? { view: { state: "ask", token }, status: 200 } : invalid();
}

async function redeem(token: string, url: URL): Promise<VerificationOutcome> {
  const client = createDogearClient({ baseUrl: apiBaseUrl() });
  try {
    const { response } = await client.POST("/api/v1/auth/verify-email", {
      body: { token },
      signal: AbortSignal.timeout(API_TIMEOUT_MS),
    });
    if (response.ok) {
      return { redirect: `${url.pathname}?${CONFIRMED}` };
    }
    if (response.status === 400) {
      return invalid();
    }
  } catch {
    return unavailable(token);
  }
  return unavailable(token);
}

export function keepLinkPrivate(headers: Headers) {
  headers.set("Cache-Control", "no-store");
  headers.set("Referrer-Policy", "no-referrer");
  headers.set("X-Robots-Tag", "noindex");
}

function invalid(): VerificationOutcome {
  return { view: { state: "invalid" }, status: 400 };
}

function unavailable(token: string): VerificationOutcome {
  return { view: { state: "unavailable", token }, status: 503 };
}
