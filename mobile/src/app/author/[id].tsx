import { useLocalSearchParams } from "expo-router";
import { AuthorScreen } from "../../books/AuthorScreen";

export default function AuthorRoute() {
  const { id } = useLocalSearchParams<{ id: string }>();
  return <AuthorScreen key={id} id={id} />;
}
