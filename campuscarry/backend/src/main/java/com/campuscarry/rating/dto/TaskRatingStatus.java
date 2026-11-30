package com.campuscarry.rating.dto;

/**
 * What GET /tasks/{id}/ratings/status tells the viewer: whether the task is
 * even eligible for rating yet, and whether they (and the other party) have
 * already submitted theirs.
 */
public record TaskRatingStatus(
        boolean eligible,
        boolean myRatingSubmitted,
        boolean counterpartRatingSubmitted
) {
}
