import type { BarcodeScanningResult, CameraViewProps, PermissionResponse } from "expo-camera";
import { PermissionStatus } from "expo";
import { useState } from "react";
import { View } from "react-native";

type Permission = Pick<PermissionResponse, "granted" | "canAskAgain" | "status">;

const GRANTED: Permission = { granted: true, canAskAgain: true, status: PermissionStatus.GRANTED };
const UNDETERMINED: Permission = { granted: false, canAskAgain: true, status: PermissionStatus.UNDETERMINED };
const DENIED: Permission = { granted: false, canAskAgain: false, status: PermissionStatus.DENIED };

const state = { current: GRANTED, answer: GRANTED, requests: 0 };

export const cameraPermission = {
  undetermined({ answer }: { answer: "grant" | "deny" }) {
    state.current = UNDETERMINED;
    state.answer = answer === "grant" ? GRANTED : DENIED;
  },
  denied({ canAskAgain = false }: { canAskAgain?: boolean } = {}) {
    state.current = { ...DENIED, canAskAgain };
    state.answer = { ...DENIED, canAskAgain };
  },
  grantInSettings() {
    state.current = GRANTED;
    state.answer = GRANTED;
  },
  get requests() {
    return state.requests;
  },
  reset() {
    state.current = GRANTED;
    state.answer = GRANTED;
    state.requests = 0;
  },
};

export function useCameraPermissions() {
  const [permission, setPermission] = useState(state.current as PermissionResponse);
  const request = async () => {
    state.requests += 1;
    const answer = { ...state.answer, expires: "never" } as PermissionResponse;
    setPermission(answer);
    return answer;
  };
  const get = async () => {
    const current = { ...state.current, expires: "never" } as PermissionResponse;
    setPermission(current);
    return current;
  };
  return [permission, request, get] as const;
}

export function CameraView(props: CameraViewProps) {
  return <View testID="camera" {...props} />;
}

export { PermissionStatus, type BarcodeScanningResult };
