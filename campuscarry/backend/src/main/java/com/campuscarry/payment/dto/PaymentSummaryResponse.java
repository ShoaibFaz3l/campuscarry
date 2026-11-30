package com.campuscarry.payment.dto;

import java.math.BigDecimal;
import java.util.List;

public record PaymentSummaryResponse(
        BigDecimal pendingPayments,
        BigDecimal paymentsMade,
        BigDecimal protectedInEscrow,
        BigDecimal refunds,
        boolean isRazorpayActive,
        List<PaymentTransactionResponse> transactions
) {}
