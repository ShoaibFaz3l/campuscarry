package com.campuscarry.admin.dto;

import com.campuscarry.user.entity.AccountStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record AdminUserSummaryResponse(
        UUID id,
        String email,
        String fullName,
        Set<String> roles,
        AccountStatus accountStatus,
        boolean active,
        BigDecimal trustScore,
        BigDecimal walletBalance,
        Instant createdAt
) {
}
