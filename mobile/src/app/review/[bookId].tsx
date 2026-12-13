import { useLocalSearchParams } from "expo-router";
import { ReviewEditorScreen } from "../../reviews/ReviewEditorScreen";

export default function ReviewRoute() {
  const { bookId } = useLocalSearchParams<{ bookId: string }>();
  return <ReviewEditorScreen key={bookId} bookId={bookId} />;
}
