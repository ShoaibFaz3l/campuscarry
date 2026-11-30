package com.campuscarry.request.dto;

import com.campuscarry.request.entity.RequestStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RequestDetailResponse(
        UUID id,
        String title,
        String description,
        String brandModel,
        CategoryResponse category,
        BigDecimal maxItemBudget,
        BigDecimal helperReward,
        BigDecimal totalAmount,
        String currency,
        String preferredShop,
        String campusHandoverLocation,
        Instant deadline,
        RequestStatus status,
        String paymentMethod,
        boolean receiptRequired,
        UUID requesterId,
        String requesterName,
        BigDecimal requesterTrustScore,
        UUID helperId,
        String helperName,
        String cancellationReason,
        Instant createdAt,
        Instant updatedAt
) {
}
