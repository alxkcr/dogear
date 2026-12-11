import { useLocalSearchParams } from "expo-router";
import { FavoriteGenresScreen } from "../discover/FavoriteGenresScreen";

export default function FavoriteGenresRoute() {
  const { after } = useLocalSearchParams<{ after?: string }>();
  return <FavoriteGenresScreen returnAfterSaving={after === "return"} />;
}
