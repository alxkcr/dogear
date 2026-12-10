export const repositoryUrl = "https://github.com/alxkcr/dogear";

export const openLibraryUrl = "https://openlibrary.org";

export function apiBaseUrl() {
  return process.env.DOGEAR_API_URL ?? "https://api.usedogear.com";
}

export function storeUrls() {
  return {
    appStore: process.env.APP_STORE_URL ?? "https://apps.apple.com/search?term=Dogear",
    playStore: process.env.PLAY_STORE_URL ?? "https://play.google.com/store/apps/details?id=com.usedogear.app",
  };
}
