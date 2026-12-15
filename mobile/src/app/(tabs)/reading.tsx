import { useSessionStatus } from "../../auth/SessionProvider";
import { SignInInvite } from "../../auth/SignInInvite";
import { ReadingScreen } from "../../reading/ReadingScreen";

export default function ReadingTab() {
  const status = useSessionStatus();
  if (status === "signedOut") {
    return <SignInInvite tab="reading" />;
  }
  if (status === "restoring") {
    return null;
  }
  return <ReadingScreen />;
}
