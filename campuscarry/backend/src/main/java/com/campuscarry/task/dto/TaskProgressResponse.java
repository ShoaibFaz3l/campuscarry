package com.campuscarry.task.dto;

import com.campuscarry.payment.entity.EscrowStatus;
import com.campuscarry.request.entity.RequestStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Combined request + escrow + task-history view for MyTasksPage and the
 * task detail screen. {@code viewerRole} tells the frontend which of the
 * two escrow-messaging variants to show ("₹850 Protected in Escrow" vs.
 * "Guaranteed Payout on OTP: ₹850").
 */
public record TaskProgressResponse(
        UUID requestId,
        String title,
        String campusHandoverLocation,
        Instant deadline,
        RequestStatus status,
        String viewerRole, // "REQUESTER" | "HELPER"
        BigDecimal itemAmount,
        BigDecimal rewardAmount,
        BigDecimal totalAmount,
        String currency,
        EscrowStatus escrowStatus,
        UUID requesterId,
        String requesterName,
        UUID helperId,
        String helperName,
        String cancellationReason,
        List<TaskStatusHistoryEntry> history,
        Instant createdAt,
        Instant updatedAt
) {
}
