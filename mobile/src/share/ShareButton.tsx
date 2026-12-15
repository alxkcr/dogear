import { Button } from "../ui/Button";
import { shareLink } from "./links";

export function ShareButton({ label, url }: { label: string; url: string }) {
  return <Button kind="secondary" label={label} onPress={() => shareLink(url)} />;
}
