package com.campuscarry.rating.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmitRatingRequest(

        @NotNull(message = "Star rating is required")
        @Min(value = 1, message = "Rating must be at least 1 star")
        @Max(value = 5, message = "Rating must be at most 5 stars")
        Integer ratingStars,

        @Size(max = 1000, message = "Feedback must be at most 1000 characters")
        String feedback
) {
}
