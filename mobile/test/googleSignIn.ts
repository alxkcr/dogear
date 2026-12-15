type Outcome = { idToken: string } | "cancel" | "fail";

const state: { outcome: Outcome; signIns: number; configured: unknown } = { outcome: "cancel", signIns: 0, configured: undefined };

export const googleAccount = {
  picks(idToken: string) {
    state.outcome = { idToken };
  },
  cancels() {
    state.outcome = "cancel";
  },
  fails() {
    state.outcome = "fail";
  },
  get signIns() {
    return state.signIns;
  },
  get configured() {
    return state.configured;
  },
  reset() {
    state.outcome = "cancel";
    state.signIns = 0;
    state.configured = undefined;
  },
};

export const statusCodes = Object.freeze({
  SIGN_IN_CANCELLED: "SIGN_IN_CANCELLED",
  IN_PROGRESS: "IN_PROGRESS",
  PLAY_SERVICES_NOT_AVAILABLE: "PLAY_SERVICES_NOT_AVAILABLE",
  SIGN_IN_REQUIRED: "SIGN_IN_REQUIRED",
  NULL_PRESENTER: "NULL_PRESENTER",
});

export const GoogleSignin = {
  configure(options: unknown) {
    state.configured = options;
  },
  async hasPlayServices() {
    return true;
  },
  async signIn() {
    state.signIns += 1;
    const { outcome } = state;
    if (outcome === "cancel") {
      return { type: "cancelled", data: null };
    }
    if (outcome === "fail") {
      throw Object.assign(new Error("DEVELOPER_ERROR"), { code: "10" });
    }
    return {
      type: "success",
      data: {
        idToken: outcome.idToken,
        serverAuthCode: null,
        scopes: [],
        user: { id: "g-1", name: null, email: "ada@example.com", photo: null, familyName: null, givenName: null },
      },
    };
  },
  async signOut() {
    return null;
  },
};

export function isErrorWithCode(error: unknown): error is { code: string; message: string } {
  return error instanceof Error && "code" in error;
}

export function isCancelledResponse(response: { type: string }) {
  return response.type === "cancelled";
}

export function isSuccessResponse(response: { type: string }) {
  return response.type === "success";
}
