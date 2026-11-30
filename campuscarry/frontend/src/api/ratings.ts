import apiClient from "./axiosClient";
import type { RatingResponse, TaskRatingStatus } from "@/types/rating";

export async function getRatingStatus(requestId: string): Promise<TaskRatingStatus> {
  const { data } = await apiClient.get<TaskRatingStatus>(`/tasks/${requestId}/ratings/status`);
  return data;
}

export async function submitRating(
  requestId: string,
  ratingStars: number,
  feedback?: string
): Promise<RatingResponse> {
  const { data } = await apiClient.post<RatingResponse>(`/tasks/${requestId}/ratings`, {
    ratingStars,
    feedback,
  });
  return data;
}
