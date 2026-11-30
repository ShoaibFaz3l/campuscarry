package com.campuscarry.payment.dto;

import com.campuscarry.payment.entity.EscrowStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentTransactionResponse(
        UUID id,
        UUID requestId,
        String requestTitle,
        BigDecimal itemAmount,
        BigDecimal rewardAmount,
        BigDecimal totalAmount,
        String currency,
        EscrowStatus escrowStatus,
        String gatewayOrderId,
        String gatewayPaymentId,
        String gatewaySignature,
        String provider,
        String failureReason,
        Instant heldAt,
        Instant releasedAt,
        Instant refundedAt,
        String payoutId,
        String payoutStatus,
        String payoutUpiId,
        Instant createdAt
) {
}
