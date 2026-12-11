import { useRouter } from "expo-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, View } from "react-native";
import { StyleSheet } from "react-native-unistyles";
import { useProfile } from "../auth/account";
import { useSessionStatus } from "../auth/SessionProvider";
import { Button } from "../ui/Button";
import { Notice } from "../ui/Notice";
import { Page, ScrollPage } from "../ui/Page";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { TextField } from "../ui/TextField";
import { Loading, problemText } from "./feedback";
import { VerifyEmailFirst } from "./VerifyEmailFirst";
import { reviewProblem, useReportReview } from "./queries";

const MAX_REASON_LENGTH = 1_000;

export function ReportReviewScreen({ reviewId, reviewer: named }: { reviewId: string; reviewer: string }) {
  const { t } = useTranslation();
  const reviewer = named || t("reviews.unnamed");
  const router = useRouter();
  const status = useSessionStatus();
  const profile = useProfile();
  const report = useReportReview(reviewId);
  const [reason, setReason] = useState("");
  const [reasonMissing, setReasonMissing] = useState(false);
  const problem = report.error ? reviewProblem(report.error) : undefined;

  const submit = () => {
    const trimmed = reason.trim();
    if (!trimmed) {
      setReasonMissing(true);
      return;
    }
    report.mutate(trimmed, {
      onSuccess: () => AccessibilityInfo.announceForAccessibility(t("reviews.reporting.sentTitle")),
    });
  };

  if (status === "signedOut") {
    return (
      <Page>
        <StateMessage
          title={t("reviews.reporting.title", { name: reviewer })}
          body={t("reviews.reporting.body")}
          action={<Button label={t("auth.logIn")} onPress={() => router.push("/sign-in")} />}
        />
      </Page>
    );
  }
  if (profile.isError) {
    return (
      <Page>
        <StateMessage
          tone="error"
          title={t("account.error")}
          body={t("book.errorBody")}
          action={<Button kind="secondary" label={t("common.retry")} onPress={() => profile.refetch()} />}
        />
      </Page>
    );
  }
  if (!profile.data) {
    return (
      <Page>
        <View style={styles.loading}>
          <Loading label={t("account.loading")} />
        </View>
      </Page>
    );
  }
  if (profile.data.emailVerified === false) {
    return (
      <Page>
        <VerifyEmailFirst
          purpose="report"
          email={profile.data.email ?? ""}
          checking={profile.isFetching}
          onCheck={() => profile.refetch()}
        />
      </Page>
    );
  }
  if (report.isSuccess) {
    return (
      <Page>
        <StateMessage
          title={t("reviews.reporting.sentTitle")}
          body={t("reviews.reporting.sentBody")}
          action={<Button kind="secondary" label={t("reviews.reporting.back")} onPress={() => router.back()} />}
        />
      </Page>
    );
  }
  return (
    <ScrollPage>
      <View style={styles.heading}>
        <Text variant="title2" accessibilityRole="header">
          {t("reviews.reporting.title", { name: reviewer })}
        </Text>
        <Text tone="secondary">{t("reviews.reporting.body")}</Text>
      </View>
      <TextField
        label={t("reviews.reporting.reason")}
        error={reasonMissing ? t("reviews.reporting.reasonRequired") : undefined}
        value={reason}
        onChangeText={(next) => {
          setReason(next);
          setReasonMissing(false);
        }}
        multiline
        textAlignVertical="top"
        maxLength={MAX_REASON_LENGTH}
      />
      <View style={styles.actions}>
        {problem ? <Notice tone="error" message={problemText(t, problem)} /> : null}
        <Button stretch label={t("reviews.reporting.send")} busy={report.isPending} onPress={submit} />
      </View>
    </ScrollPage>
  );
}

const styles = StyleSheet.create((theme) => ({
  loading: {
    paddingVertical: theme.space.lg,
  },
  heading: {
    gap: theme.space.xs,
  },
  actions: {
    gap: theme.space.sm,
  },
}));
