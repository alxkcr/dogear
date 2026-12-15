import { defineMiddleware } from "astro:middleware";
import {
  LANGUAGE_COOKIE,
  homePath,
  isLanguage,
  preferredLanguage,
  bookPath,
  profilePath,
  resetPasswordPath,
  verifyEmailPath,
  type Language,
} from "./i18n/language";
import { keepLinkPrivate } from "./lib/privateLink";

const ONE_YEAR_IN_SECONDS = 60 * 60 * 24 * 365;

const BY_READER_LANGUAGE: Record<string, (language: Language) => string> = {
  [homePath("en")]: homePath,
  [verifyEmailPath("en")]: verifyEmailPath,
  [resetPasswordPath("en")]: resetPasswordPath,
};

const SHARE_ROUTES = [
  { pattern: /^\/books\/([^/]+)\/?$/, path: bookPath },
  { pattern: /^\/u\/([^/]+)\/?$/, path: profilePath },
];

function byReaderLanguage(pathname: string): ((language: Language) => string) | undefined {
  const fixed = BY_READER_LANGUAGE[pathname];
  if (fixed) {
    return fixed;
  }
  for (const { pattern, path } of SHARE_ROUTES) {
    const id = pathname.match(pattern)?.[1];
    if (id) {
      return (language) => path(language, id);
    }
  }
  return undefined;
}

export const onRequest = defineMiddleware(async (context, next) => {
  const { url, cookies, request, redirect } = context;

  const chosen = url.searchParams.get("lang");
  if (isLanguage(chosen)) {
    cookies.set(LANGUAGE_COOKIE, chosen, {
      path: "/",
      maxAge: ONE_YEAR_IN_SECONDS,
      sameSite: "lax",
      httpOnly: true,
      secure: url.protocol === "https:",
    });
    url.searchParams.delete("lang");
    return redirect(url.pathname + url.search, 302);
  }

  const localized = byReaderLanguage(url.pathname);
  if (!localized || request.method !== "GET") {
    return next();
  }

  const remembered = cookies.get(LANGUAGE_COOKIE)?.value;
  const language = isLanguage(remembered) ? remembered : preferredLanguage(request.headers.get("accept-language"));
  if (language !== "en") {
    const response = redirect(localized(language) + url.search, 302);
    if (url.searchParams.has("token")) {
      keepLinkPrivate(response.headers);
    }
    varyByLanguage(response);
    return response;
  }
  const response = await next();
  varyByLanguage(response);
  return response;
});

function varyByLanguage(response: Response) {
  response.headers.append("Vary", "Accept-Language, Cookie");
  if (!response.headers.has("Cache-Control")) {
    response.headers.set("Cache-Control", "private, no-cache");
  }
}
