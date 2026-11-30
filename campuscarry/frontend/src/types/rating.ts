export interface RatingResponse {
  id: string;
  requestId: string;
  raterId: string;
  raterName: string;
  ratedUserId: string;
  ratingStars: number;
  feedback: string | null;
  createdAt: string;
}

export interface TaskRatingStatus {
  eligible: boolean;
  myRatingSubmitted: boolean;
  counterpartRatingSubmitted: boolean;
}
