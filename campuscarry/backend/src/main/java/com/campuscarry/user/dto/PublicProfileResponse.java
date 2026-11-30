package com.campuscarry.user.dto;

import com.campuscarry.user.entity.VerificationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Reduced profile view shown to other users, e.g. viewing a helper before
 * accepting a task. Deliberately omits email, phone, and other PII.
 */
public record PublicProfileResponse(
        UUID id,
        String fullName,
        String avatarUrl,
        String campusId,
        VerificationStatus verificationStatus,
        BigDecimal trustScore,
        int totalTasksCompleted,
        BigDecimal averageRating,
        Instant memberSince
) {
}
