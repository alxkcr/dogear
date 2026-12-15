import { useRouter } from "expo-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useMoveShelfEntry } from "../shelf/queries";
import { Button } from "../ui/Button";
import { Notice } from "../ui/Notice";
import { Sheet } from "../ui/Sheet";
import { TextField } from "../ui/TextField";
import { formatPercent } from "./format";
import { useRecordProgress, type Reading } from "./queries";

type Props = {
  reading: Reading;
  onClose: () => void;
  onDone: (message: string) => void;
};

const DIGITS = /^\d{1,5}$/;

export function ProgressSheet({ reading, onClose, onDone }: Props) {
  const { t, i18n } = useTranslation();
  const router = useRouter();
  const bookId = reading.bookId ?? "";
  const title = reading.title ?? "";
  const total = reading.totalPages ?? 0;
  const record = useRecordProgress(bookId);
  const finish = useMoveShelfEntry(bookId);
  const [page, setPage] = useState("");
  const [invalid, setInvalid] = useState(false);
  const busy = record.isPending || finish.isPending;

  const save = () => {
    const entered = page.trim();
    if (!DIGITS.test(entered) || Number(entered) > total) {
      setInvalid(true);
      return;
    }
    if (busy) {
      return;
    }
    const reached = Number(entered);
    record.mutate(reached, { onSuccess: () => onDone(t("reading.saved", { page: reached, title })) });
  };

  const finishBook = () => {
    if (busy) {
      return;
    }
    finish.mutate({ status: "READ" }, { onSuccess: () => onDone(t("reading.finished", { title })) });
  };

  const openBook = () => {
    onClose();
    router.push(`/book/${bookId}`);
  };

  return (
    <Sheet
      title={title}
      subtitle={t("reading.progress", {
        page: reading.currentPage ?? 0,
        total,
        percent: formatPercent(reading.percentage, i18n.language),
      })}
      closeLabel={t("reading.close")}
      onClose={onClose}
    >
      <TextField
        label={t("reading.page")}
        hint={t("reading.pageHint", { total })}
        error={invalid ? t("reading.pageError", { total }) : undefined}
        placeholder={String(reading.currentPage ?? 0)}
        value={page}
        onChangeText={(typed) => {
          setPage(typed);
          setInvalid(false);
        }}
        autoFocus
        keyboardType="number-pad"
        inputMode="numeric"
        maxLength={5}
        returnKeyType="done"
        onSubmitEditing={save}
      />
      <Button stretch label={t("reading.savePage")} busy={record.isPending} onPress={save} />
      <Button stretch kind="secondary" label={t("reading.finish")} busy={finish.isPending} onPress={finishBook} />
      <Button stretch kind="plain" label={t("reading.openBook")} onPress={openBook} />
      {record.isError || finish.isError ? <Notice tone="error" message={t("reading.saveError")} /> : null}
    </Sheet>
  );
}
