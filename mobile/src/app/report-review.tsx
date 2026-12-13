import { useLocalSearchParams } from "expo-router";
import { ReportReviewScreen } from "../reviews/ReportReviewScreen";

export default function ReportReviewRoute() {
  const { reviewId, reviewer } = useLocalSearchParams<{ reviewId: string; reviewer?: string }>();
  return <ReportReviewScreen key={reviewId} reviewId={reviewId} reviewer={reviewer ?? ""} />;
}
