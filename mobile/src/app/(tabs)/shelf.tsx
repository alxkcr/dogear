import { useSessionStatus } from "../../auth/SessionProvider";
import { SignInInvite } from "../../auth/SignInInvite";
import { ShelfScreen } from "../../shelf/ShelfScreen";

export default function ShelfTab() {
  const status = useSessionStatus();
  if (status === "signedOut") {
    return <SignInInvite tab="shelf" />;
  }
  if (status === "restoring") {
    return null;
  }
  return <ShelfScreen />;
}
