import { useLocalSearchParams } from "expo-router";
import { GenreScreen } from "../../books/GenreScreen";

export default function GenreRoute() {
  const { genre } = useLocalSearchParams<{ genre: string }>();
  return <GenreScreen key={genre} genre={genre} />;
}
