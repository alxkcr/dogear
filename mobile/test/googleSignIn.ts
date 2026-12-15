type Outcome = { idToken: string } | "cancel" | "fail";

const state: { outcome: Outcome; signIns: number } = { outcome: "cancel", signIns: 0 };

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
  reset() {
    state.outcome = "cancel";
    state.signIns = 0;
  },
};

export const statusCodes = { SIGN_IN_CANCELLED: "SIGN_IN_CANCELLED", IN_PROGRESS: "IN_PROGRESS" };

export const GoogleSignin = {
  configure() {},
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
    return { type: "success", data: { idToken: outcome.idToken } };
  },
  async signOut() {
    return null;
  },
};

export function isErrorWithCode(error: unknown): error is { code: string } {
  return error instanceof Error && "code" in error;
}

export function isCancelledResponse(response: { type: string }) {
  return response.type === "cancelled";
}
