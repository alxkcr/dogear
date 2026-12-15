import { useLocalSearchParams } from "expo-router";
import { ResetPasswordScreen } from "../auth/ResetPasswordScreen";

export default function ResetPasswordRoute() {
  const { token } = useLocalSearchParams<{ token?: string }>();
  return <ResetPasswordScreen token={token} />;
}
