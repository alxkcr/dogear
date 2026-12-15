import { useLocalSearchParams } from "expo-router";
import { PublicProfileScreen } from "../../share/PublicProfileScreen";

export default function PublicProfileRoute() {
  const { id } = useLocalSearchParams<{ id: string }>();
  return <PublicProfileScreen key={id} id={id} />;
}
