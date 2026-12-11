import * as Sentry from "@sentry/react-native";
import { isProductionBuild, sentryDsn } from "./config";

const enabled = isProductionBuild && Boolean(sentryDsn);

export function initCrashReporting() {
  if (!enabled) {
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

export function withCrashReporting(component: Parameters<typeof Sentry.wrap>[0]) {
  return enabled ? Sentry.wrap(component) : component;
}
