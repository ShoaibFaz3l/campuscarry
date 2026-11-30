package com.campuscarry.rating.dto;

import java.time.Instant;
import java.util.UUID;

public record RatingResponse(
        UUID id,
        UUID requestId,
        UUID raterId,
        String raterName,
        UUID ratedUserId,
        int ratingStars,
        String feedback,
        Instant createdAt
) {
}
