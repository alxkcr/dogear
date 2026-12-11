import { useTranslation } from "react-i18next";
import { EmptyTab } from "../../ui/EmptyTab";

export default function ShelfTab() {
  const { t } = useTranslation();
  return <EmptyTab tab="shelf" searchAction={t("shelf.searchBooks")} />;
}
