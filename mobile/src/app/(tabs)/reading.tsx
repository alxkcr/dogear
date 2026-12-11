import { useTranslation } from "react-i18next";
import { EmptyTab } from "../../ui/EmptyTab";

export default function ReadingTab() {
  const { t } = useTranslation();
  return <EmptyTab tab="reading" searchAction={t("reading.searchBooks")} />;
}
