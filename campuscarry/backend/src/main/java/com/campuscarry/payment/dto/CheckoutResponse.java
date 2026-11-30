package com.campuscarry.payment.dto;

import com.campuscarry.payment.entity.EscrowStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record CheckoutResponse(
        UUID transactionId,
        UUID requestId,
        String gatewayOrderId,
        String razorpayKeyId,
        BigDecimal itemAmount,
        BigDecimal rewardAmount,
        BigDecimal totalAmount,
        Long amountInPaise,
        String currency,
        EscrowStatus escrowStatus,
        boolean isRazorpayEnabled,
        String provider
) {}
