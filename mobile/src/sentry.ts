import * as Sentry from "@sentry/react-native";
import { sentryDsn } from "./config";

export function initCrashReporting() {
  if (__DEV__ || !sentryDsn) {
    return;
  }
  Sentry.init({
    dsn: sentryDsn,
    sendDefaultPii: false,
    tracesSampleRate: 0,
    enableAutoPerformanceTracing: false,
    enableAutoSessionTracking: false,
    enableUserInteractionTracing: false,
    attachScreenshot: false,
    attachViewHierarchy: false,
    maxBreadcrumbs: 0,
    beforeSend(event) {
      delete event.user;
      delete event.request;
      return event;
    },
  });
}

export const withCrashReporting = Sentry.wrap;
