import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Pressable, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { useEditions, type Edition } from "../books/queries";
import { Button } from "../ui/Button";
import { Icon } from "../ui/Icon";
import { Notice } from "../ui/Notice";
import { Sheet } from "../ui/Sheet";
import { Text } from "../ui/Text";
import { TextField } from "../ui/TextField";
import {
  SHELF_STATUSES,
  useMoveShelfEntry,
  useRemoveShelfEntry,
  type ShelfEntry,
  type ShelfMove,
  type ShelfStatus,
} from "./queries";

type Props = {
  entry: ShelfEntry;
  onClose: () => void;
  onDone: (message: string) => void;
};

const PAGES = /^[1-9]\d{0,4}$/;

function actionLabel(from: ShelfStatus, to: ShelfStatus) {
  if (to === "READING") {
    return from === "READ" ? "shelf.reread" : "shelf.start";
  }
  if (from === "READING" && to === "READ") {
    return "shelf.finish";
  }
  if (from === "READING" && to === "DID_NOT_FINISH") {
    return "shelf.abandon";
  }
  return undefined;
}

export function EntryActions({ entry, onClose, onDone }: Props) {
  const { t } = useTranslation();
  const [step, setStep] = useState<"actions" | "start" | "remove">("actions");
  const bookId = entry.book?.id ?? "";
  const title = entry.book?.title ?? "";
  const status = entry.status ?? "WANT_TO_READ";
  const move = useMoveShelfEntry(bookId);
  const remove = useRemoveShelfEntry(bookId);
  const busy = move.isPending || remove.isPending;
  const primary: ShelfStatus = status === "READING" ? "READ" : "READING";
  const targets = [primary, ...SHELF_STATUSES.filter((other) => other !== status && other !== primary)];

  const label = (to: ShelfStatus) => {
    const named = actionLabel(status, to);
    return named ? t(named) : t("shelf.moveTo", { status: t(`shelving.status.${to}`) });
  };

  const moveTo = (next: ShelfMove) => {
    if (busy) {
      return;
    }
    move.mutate(next, {
      onSuccess: () => onDone(t("shelf.moved", { title, status: t(`shelving.status.${next.status}`) })),
    });
  };

  const removeEntry = () => {
    if (busy) {
      return;
    }
    remove.mutate(undefined, { onSuccess: () => onDone(t("shelf.removed", { title })) });
  };

  const failed = move.isError || remove.isError;

  return (
    <Sheet
      title={title}
      subtitle={t("shelving.onShelf", { status: t(`shelving.status.${status}`) })}
      closeLabel={t("shelf.close")}
      onClose={onClose}
    >
      {step === "actions" ? (
        <>
          {targets.map((to) => (
            <Button
              key={to}
              stretch
              kind={to === primary ? "primary" : "secondary"}
              label={label(to)}
              busy={move.isPending && move.variables?.status === to}
              onPress={() => (to === "READING" ? setStep("start") : moveTo({ status: to }))}
            />
          ))}
          <Button stretch kind="plain" label={t("shelf.remove")} onPress={() => setStep("remove")} />
        </>
      ) : step === "start" ? (
        <StartForm
          bookId={bookId}
          label={label("READING")}
          busy={move.isPending}
          onSubmit={moveTo}
          onBack={() => setStep("actions")}
        />
      ) : (
        <>
          <Text variant="label">{t("shelf.removeTitle", { title })}</Text>
          <Text tone="secondary">{t("shelf.removeBody")}</Text>
          <Button stretch label={t("shelf.remove")} busy={remove.isPending} onPress={removeEntry} />
          <Button stretch kind="secondary" label={t("shelf.keep")} onPress={() => setStep("actions")} />
        </>
      )}
      {failed ? <Notice tone="error" message={t("shelf.actionError")} /> : null}
    </Sheet>
  );
}

type StartFormProps = {
  bookId: string;
  label: string;
  busy: boolean;
  onSubmit: (move: ShelfMove) => void;
  onBack: () => void;
};

function StartForm({ bookId, label, busy, onSubmit, onBack }: StartFormProps) {
  const { t } = useTranslation();
  const editions = useEditions(bookId);
  const [pages, setPages] = useState("");
  const [editionId, setEditionId] = useState<string>();
  const [invalid, setInvalid] = useState(false);
  const withPages = editions.items.filter((edition) => edition.id && edition.pageCount);

  const submit = () => {
    const entered = pages.trim();
    if (!PAGES.test(entered)) {
      setInvalid(true);
      return;
    }
    onSubmit({ status: "READING", totalPages: Number(entered), ...(editionId ? { editionId } : {}) });
  };

  const typePages = (typed: string) => {
    setPages(typed);
    setEditionId(undefined);
    setInvalid(false);
  };

  const choose = (edition: Edition) => {
    setEditionId(edition.id);
    setPages(String(edition.pageCount));
    setInvalid(false);
  };

  return (
    <>
      <TextField
        label={t("shelf.pages")}
        hint={t("shelf.pagesHint")}
        error={invalid ? t("shelf.pagesError") : undefined}
        value={pages}
        onChangeText={typePages}
        keyboardType="number-pad"
        inputMode="numeric"
        maxLength={5}
        returnKeyType="done"
        onSubmitEditing={submit}
      />
      {withPages.length > 0 ? (
        <View accessibilityRole="radiogroup" accessibilityLabel={t("shelf.editions")}>
          <Text variant="label">{t("shelf.editions")}</Text>
          {withPages.map((edition) => (
            <EditionOption
              key={edition.id}
              edition={edition}
              selected={edition.id === editionId}
              onPress={() => choose(edition)}
            />
          ))}
        </View>
      ) : null}
      <Button stretch label={label} busy={busy} onPress={submit} />
      <Button stretch kind="plain" label={t("shelf.back")} onPress={onBack} />
    </>
  );
}

function EditionOption({ edition, selected, onPress }: { edition: Edition; selected: boolean; onPress: () => void }) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const heading = [edition.publisher ?? t("book.unknownPublisher"), edition.publishDate].filter(Boolean).join(", ");
  const pages = t("book.pages", { count: edition.pageCount ?? 0 });
  return (
    <Pressable
      accessibilityRole="radio"
      accessibilityLabel={`${heading}, ${pages}`}
      accessibilityState={{ checked: selected }}
      onPress={onPress}
      style={({ pressed }) => [styles.option, pressed && styles.pressed]}
    >
      <View style={styles.optionText}>
        <Text>{heading}</Text>
        <Text variant="callout" tone="secondary">
          {pages}
        </Text>
      </View>
      {selected ? <Icon name="check" color={theme.colors.text.accent} /> : null}
    </Pressable>
  );
}

const styles = StyleSheet.create((theme) => ({
  option: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.md,
    minHeight: theme.size.control,
    paddingVertical: theme.space.xs,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: theme.colors.line.divider,
  },
  optionText: {
    flex: 1,
  },
  pressed: {
    backgroundColor: theme.colors.background.sunken,
  },
}));
