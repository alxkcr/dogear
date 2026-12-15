import type { TFunction } from "i18next";
import { ProviderFailure, providerName, type Provider } from "./providers";

export type Field = "email" | "password" | "displayName" | "currentPassword" | "newPassword";

type FieldMessage =
  | "emailRequired"
  | "emailInvalid"
  | "emailTooLong"
  | "passwordRequired"
  | "nameRequired"
  | "nameTooLong"
  | "passwordTooShort"
  | "passwordTooLong"
  | "passwordRepeated"
  | "passwordCommon"
  | "passwordContext"
  | "currentPasswordRequired"
  | "currentPasswordWrong"
  | "invalid";

type ProviderMessage =
  | "providerFailed"
  | "providerRejected"
  | "providerUnavailable"
  | "providerEmailUnverified"
  | "identityLinkedElsewhere"
  | "lastLoginMethod";

type FormMessage =
  | { key: "invalidCredentials" | "existingAccount" | "emailNotVerified" | "tooManyAttemptsLater" | "offline" | "unexpected" }
  | { key: ProviderMessage }
  | { key: "tooManyAttempts"; minutes: number };

export type Problem = {
  fields: Partial<Record<Field, FieldMessage>>;
  form?: FormMessage;
};

type ProblemBody = { type?: string; errors?: { field?: string; message?: string }[] };

const SECONDS_PER_MINUTE = 60;
const FIELDS: readonly string[] = ["email", "password", "displayName", "currentPassword", "newPassword"] satisfies Field[];

const PROVIDER_PROBLEMS: Record<string, ProviderMessage | undefined> = {
  "invalid-id-token": "providerRejected",
  "invalid-authorization-code": "providerRejected",
  "provider-unavailable": "providerUnavailable",
  "unverified-provider-email": "providerEmailUnverified",
  "identity-already-linked": "identityLinkedElsewhere",
  "last-login-method": "lastLoginMethod",
};

const EMAIL = /^[^\s@]+@[^\s@]+$/;
const MIN_PASSWORD_LENGTH = 12;

export function emailProblem(email: string): FieldMessage | undefined {
  if (!email) {
    return "emailRequired";
  }
  return EMAIL.test(email) ? undefined : "emailInvalid";
}

export function newPasswordProblem(password: string): FieldMessage | undefined {
  return [...password].length < MIN_PASSWORD_LENGTH ? "passwordTooShort" : undefined;
}

export class ProblemError extends Error {
  constructor(readonly problem: Problem) {
    super("The request was rejected");
  }
}

function isField(field: string | undefined): field is Field {
  return field !== undefined && FIELDS.includes(field);
}

function fieldMessage(field: Field, message: string): FieldMessage {
  const blank = message.includes("blank");
  const tooLong = message.startsWith("size") || message.includes("at most");
  if (field === "email") {
    return blank ? "emailRequired" : tooLong ? "emailTooLong" : message.includes("email") ? "emailInvalid" : "invalid";
  }
  if (field === "displayName") {
    return blank ? "nameRequired" : tooLong ? "nameTooLong" : "invalid";
  }
  if (field === "currentPassword") {
    return blank ? "currentPasswordRequired" : "invalid";
  }
  if (blank) return "passwordRequired";
  if (message.includes("at least")) return "passwordTooShort";
  if (tooLong) return "passwordTooLong";
  if (message.includes("repeat")) return "passwordRepeated";
  if (message.includes("common")) return "passwordCommon";
  if (message.includes("must not contain")) return "passwordContext";
  return "invalid";
}

export function problemFromResponse(response: Response, body: unknown): Problem {
  const { errors = [], type = "" } = (body ?? {}) as ProblemBody;
  if (response.status === 429) {
    const seconds = Number(response.headers.get("Retry-After"));
    return {
      fields: {},
      form:
        seconds > 0
          ? { key: "tooManyAttempts", minutes: Math.ceil(seconds / SECONDS_PER_MINUTE) }
          : { key: "tooManyAttemptsLater" },
    };
  }
  if (type.endsWith("/invalid-credentials")) {
    return { fields: {}, form: { key: "invalidCredentials" } };
  }
  if (type.endsWith("/email-not-verified")) {
    return { fields: {}, form: { key: "emailNotVerified" } };
  }
  const providerProblem = PROVIDER_PROBLEMS[type.slice(type.lastIndexOf("/") + 1)];
  if (providerProblem) {
    return { fields: {}, form: { key: providerProblem } };
  }
  const fields: Problem["fields"] = {};
  for (const error of errors) {
    if (isField(error.field) && !fields[error.field]) {
      fields[error.field] = fieldMessage(error.field, error.message ?? "");
    }
  }
  if (response.status === 400 && Object.keys(fields).length > 0) {
    return { fields };
  }
  return { fields: {}, form: { key: "unexpected" } };
}

export function problemFromError(error: unknown): Problem {
  if (error instanceof ProblemError) {
    return error.problem;
  }
  if (error instanceof ProviderFailure) {
    return { fields: {}, form: { key: "providerFailed" } };
  }
  return { fields: {}, form: { key: isNetworkFailure(error) ? "offline" : "unexpected" } };
}

function isNetworkFailure(error: unknown) {
  return error instanceof TypeError || (error as { name?: unknown } | null)?.name === "TypeError";
}

export function fieldText(t: TFunction, message: FieldMessage | undefined) {
  return message ? t(`auth.field.${message}`) : undefined;
}

export function formText(t: TFunction, message: FormMessage | undefined, provider?: Provider) {
  if (!message) {
    return undefined;
  }
  return message.key === "tooManyAttempts"
    ? t("auth.problem.tooManyAttempts", { count: message.minutes })
    : t(`auth.problem.${message.key}`, { provider: provider ? providerName(provider) : "" });
}
