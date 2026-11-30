package com.campuscarry.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Generic inbound webhook payload. A real Razorpay/Cashfree integration
 * would carry a provider-specific envelope (and a signature header to
 * verify) — this shape is the minimal common denominator our
 * {@link com.campuscarry.payment.service.PaymentTransactionService} needs,
 * and is also what the sandbox simulator constructs internally so both
 * paths share one code path.
 */
public record WebhookEventRequest(

        @NotBlank(message = "gatewayEventId is required")
        String gatewayEventId,

        @NotBlank(message = "gatewayOrderId is required")
        String gatewayOrderId,

        String gatewayPaymentId,

        @NotNull(message = "outcome is required")
        PaymentOutcome outcome,

        String failureReason
) {
}
