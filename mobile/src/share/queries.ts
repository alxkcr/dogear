import type { components } from "@dogear/api-client";
import { useQuery } from "@tanstack/react-query";
import { api } from "../api";
import { unwrap } from "../books/queries";

export type PublicProfile = components["schemas"]["PublicProfileResponse"];

export function usePublicProfile(userId: string) {
  return useQuery({
    queryKey: ["profiles", userId],
    queryFn: async ({ signal }) =>
      unwrap(await api.GET("/api/v1/profiles/{userId}", { params: { path: { userId } }, signal })),
  });
}
