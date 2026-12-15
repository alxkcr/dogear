import { Platform, Share } from "react-native";
import { websiteUrl } from "../config";

export function bookLink(id: string) {
  return `${websiteUrl}/books/${id}`;
}

export function profileLink(userId: string) {
  return `${websiteUrl}/u/${userId}`;
}

export async function shareLink(url: string) {
  try {
    await Share.share(Platform.OS === "ios" ? { url } : { message: url });
  } catch {
    return;
  }
}
