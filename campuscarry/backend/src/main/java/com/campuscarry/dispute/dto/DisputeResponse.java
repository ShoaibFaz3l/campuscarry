package com.campuscarry.dispute.dto;

import com.campuscarry.dispute.entity.DisputeReason;
import com.campuscarry.dispute.entity.DisputeResolution;
import com.campuscarry.dispute.entity.DisputeStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DisputeResponse(
        UUID id,
        UUID requestId,
        String requestTitle,
        UUID raisedById,
        String raisedByName,
        UUID againstUserId,
        String againstUserName,
        DisputeReason reason,
        String description,
        DisputeStatus status,
        DisputeResolution resolution,
        String resolutionNotes,
        BigDecimal splitHelperAmount,
        BigDecimal splitRequesterAmount,
        BigDecimal totalAmount,
        String currency,
        String receiptImageUrl,
        List<DisputeEvidenceResponse> evidence,
        Instant resolvedAt,
        Instant createdAt
) {
}
