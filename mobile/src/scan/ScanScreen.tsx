import { CameraView, PermissionStatus, useCameraPermissions, type BarcodeScanningResult } from "expo-camera";
import { useRouter } from "expo-router";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { AccessibilityInfo, ActivityIndicator, AppState, Linking, View } from "react-native";
import { StyleSheet, useUnistyles } from "react-native-unistyles";
import { useIsbnLookup } from "../books/queries";
import { Button } from "../ui/Button";
import { Page } from "../ui/Page";
import { StateMessage } from "../ui/StateMessage";
import { Text } from "../ui/Text";
import { useShowAfterDelay } from "../ui/useShowAfterDelay";
import { isbnFromBarcode } from "./isbn";

export function ScanScreen() {
  const [isbn, setIsbn] = useState<string | null>(null);

  return (
    <Page>{isbn ? <Lookup isbn={isbn} onScanAgain={() => setIsbn(null)} /> : <CameraGate onIsbn={setIsbn} />}</Page>
  );
}

function CameraGate({ onIsbn }: { onIsbn: (isbn: string) => void }) {
  const { t } = useTranslation();
  const router = useRouter();
  const [permission, requestPermission, getPermission] = useCameraPermissions();
  const undetermined = permission?.status === PermissionStatus.UNDETERMINED;
  const denied = permission?.granted === false && !undetermined;

  useEffect(() => {
    if (!denied) {
      return;
    }
    const subscription = AppState.addEventListener("change", (state) => {
      if (state === "active") {
        getPermission();
      }
    });
    return () => subscription.remove();
  }, [denied, getPermission]);

  useEffect(() => {
    if (undetermined) {
      requestPermission();
    }
  }, [undetermined, requestPermission]);

  if (!permission || undetermined) {
    return null;
  }
  if (permission.granted) {
    return <Scanner onIsbn={onIsbn} />;
  }
  return (
    <StateMessage
      title={t("scan.deniedTitle")}
      body={permission.canAskAgain ? t("scan.askBody") : t("scan.deniedBody")}
      action={
        <View style={styles.actions}>
          {permission.canAskAgain ? (
            <Button label={t("scan.allowCamera")} onPress={() => requestPermission()} />
          ) : (
            <Button label={t("scan.openSettings")} onPress={() => Linking.openSettings()} />
          )}
          <Button kind="secondary" label={t("common.searchBooks")} onPress={() => router.navigate("/search")} />
        </View>
      }
    />
  );
}

function Scanner({ onIsbn }: { onIsbn: (isbn: string) => void }) {
  const { t } = useTranslation();
  const [notIsbn, setNotIsbn] = useState(false);
  useAnnouncement(notIsbn ? t("scan.notIsbn") : null);

  const onBarcodeScanned = ({ data }: BarcodeScanningResult) => {
    const isbn = isbnFromBarcode(data);
    if (isbn) {
      onIsbn(isbn);
    } else {
      setNotIsbn(true);
    }
  };

  return (
    <View style={styles.scanner}>
      <View style={styles.intro}>
        <Text variant="title2" accessibilityRole="header">
          {t("scan.title")}
        </Text>
        <Text tone="secondary">{t("scan.hint")}</Text>
      </View>
      <CameraView
        style={styles.camera}
        accessibilityLabel={t("scan.camera")}
        barcodeScannerSettings={{ barcodeTypes: ["ean13"] }}
        onBarcodeScanned={onBarcodeScanned}
      />
      {notIsbn ? <Text accessibilityLiveRegion="polite">{t("scan.notIsbn")}</Text> : null}
    </View>
  );
}

function Lookup({ isbn, onScanAgain }: { isbn: string; onScanAgain: () => void }) {
  const { t } = useTranslation();
  const router = useRouter();
  const lookup = useIsbnLookup(isbn);
  useAnnouncement(
    lookup.data === null ? t("scan.notFoundTitle", { isbn }) : lookup.isError ? t("scan.errorTitle") : null,
  );

  useEffect(() => {
    if (lookup.data) {
      router.replace({ pathname: "/book/[id]", params: { id: lookup.data } });
    }
  }, [lookup.data, router]);

  if (lookup.data === null) {
    return (
      <StateMessage
        title={t("scan.notFoundTitle", { isbn })}
        body={t("scan.notFoundBody")}
        action={
          <View style={styles.actions}>
            <Button label={t("scan.scanAgain")} onPress={onScanAgain} />
            <Button kind="secondary" label={t("common.searchBooks")} onPress={() => router.navigate("/search")} />
          </View>
        }
      />
    );
  }
  if (lookup.isError) {
    return (
      <StateMessage
        tone="error"
        title={t("scan.errorTitle")}
        body={t("scan.errorBody")}
        action={
          <View style={styles.actions}>
            <Button kind="secondary" label={t("common.retry")} onPress={() => lookup.refetch()} />
            <Button kind="secondary" label={t("scan.scanAgain")} onPress={onScanAgain} />
          </View>
        }
      />
    );
  }
  return <LookingUp isbn={isbn} />;
}

function LookingUp({ isbn }: { isbn: string }) {
  const { t } = useTranslation();
  const { theme } = useUnistyles();
  const visible = useShowAfterDelay();
  useAnnouncement(visible ? t("scan.lookingUp", { isbn }) : null);
  if (!visible) {
    return null;
  }
  return (
    <View style={styles.lookingUp}>
      <ActivityIndicator color={theme.colors.text.secondary} />
      <Text tone="secondary" accessibilityLiveRegion="polite">
        {t("scan.lookingUp", { isbn })}
      </Text>
    </View>
  );
}

function useAnnouncement(message: string | null) {
  useEffect(() => {
    if (message) {
      AccessibilityInfo.announceForAccessibility(message);
    }
  }, [message]);
}

const styles = StyleSheet.create((theme, runtime) => ({
  scanner: {
    flex: 1,
    gap: theme.space.md,
    paddingTop: theme.space.md,
    paddingBottom: runtime.insets.bottom + theme.space.lg,
  },
  intro: {
    gap: theme.space.xs,
  },
  camera: {
    flex: 1,
    borderRadius: theme.radius.card,
    overflow: "hidden",
    backgroundColor: theme.colors.background.sunken,
  },
  actions: {
    gap: theme.space.sm,
  },
  lookingUp: {
    flexDirection: "row",
    alignItems: "center",
    gap: theme.space.sm,
    paddingVertical: theme.space.lg,
  },
}));
