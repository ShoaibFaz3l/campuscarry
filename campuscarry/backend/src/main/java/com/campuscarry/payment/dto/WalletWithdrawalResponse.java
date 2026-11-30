package com.campuscarry.payment.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WalletWithdrawalResponse(
        UUID id,
        BigDecimal amount,
        String currency,
        String payoutId,
        String payoutMode,
        String targetUpiId,
        String status,
        String failureReason,
        Instant createdAt,
        Instant processedAt
) {
}
