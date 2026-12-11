import { useTranslation } from "react-i18next";
import { useSessionStatus } from "../../auth/SessionProvider";
import { SignInInvite } from "../../auth/SignInInvite";
import { EmptyTab } from "../../ui/EmptyTab";

export default function ShelfTab() {
  const { t } = useTranslation();
  const status = useSessionStatus();
  if (status === "signedOut") {
    return <SignInInvite tab="shelf" />;
  }
  return <EmptyTab tab="shelf" searchAction={t("shelf.searchBooks")} />;
}
