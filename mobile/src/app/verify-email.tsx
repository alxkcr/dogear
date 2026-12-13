import { useLocalSearchParams } from "expo-router";
import { VerifyEmailScreen } from "../auth/VerifyEmailScreen";

export default function VerifyEmailRoute() {
  const { token } = useLocalSearchParams<{ token?: string }>();
  return <VerifyEmailScreen token={token} />;
}
