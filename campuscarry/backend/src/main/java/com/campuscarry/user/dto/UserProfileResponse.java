package com.campuscarry.user.dto;

import com.campuscarry.user.entity.AccountStatus;
import com.campuscarry.user.entity.VerificationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Full profile view returned to the authenticated owner ({@code GET /users/me}).
 * See {@link PublicProfileResponse} for the reduced view shown to other users.
 */
public record UserProfileResponse(
        UUID id,
        String email,
        String phone,
        String fullName,
        String campusId,
        String studentIdNumber,
        String avatarUrl,
        boolean emailVerified,
        boolean phoneVerified,
        AccountStatus accountStatus,
        VerificationStatus verificationStatus,
        Set<String> roles,
        BigDecimal trustScore,
        int totalTasksCompleted,
        int totalTasksCancelled,
        BigDecimal averageRating,
        BigDecimal walletBalance,
        String upiId,
        String bankAccountNumber,
        String bankIfsc,
        String accountHolderName,
        boolean autoPayoutEnabled,
        Instant memberSince
) {
}
