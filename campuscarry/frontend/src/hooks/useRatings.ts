import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as ratingsApi from "@/api/ratings";

export function useRatingStatus(requestId: string | undefined) {
  return useQuery({
    queryKey: ["ratings", "status", requestId],
    queryFn: () => ratingsApi.getRatingStatus(requestId as string),
    enabled: Boolean(requestId),
  });
}

export function useSubmitRating(requestId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ ratingStars, feedback }: { ratingStars: number; feedback?: string }) =>
      ratingsApi.submitRating(requestId, ratingStars, feedback),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["ratings", "status", requestId] });
    },
  });
}
