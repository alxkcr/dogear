import { Redirect } from "expo-router";
import { useSessionStatus } from "../auth/SessionProvider";

export default function Index() {
  const status = useSessionStatus();
  if (status === "restoring") {
    return null;
  }
  return <Redirect href={status === "signedIn" ? "/reading" : "/search"} />;
}
