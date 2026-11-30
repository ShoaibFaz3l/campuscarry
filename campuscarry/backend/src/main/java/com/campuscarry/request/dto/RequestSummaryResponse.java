package com.campuscarry.request.dto;

import com.campuscarry.request.entity.RequestStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Card-sized view for the marketplace feed grid — keeps payload light for list pages. */
public record RequestSummaryResponse(
        UUID id,
        String title,
        String brandModel,
        CategoryResponse category,
        BigDecimal maxItemBudget,
        BigDecimal helperReward,
        BigDecimal totalAmount,
        String currency,
        String campusHandoverLocation,
        Instant deadline,
        RequestStatus status,
        String paymentMethod,
        boolean receiptRequired,
        UUID requesterId,
        String requesterName,
        BigDecimal requesterTrustScore,
        Instant createdAt
) {
}
