package com.campuscarry.payment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Body for {@code POST /payments/sandbox/simulate} — the "Success/Fail
 * toggle" button in CheckoutModal. Only enabled while no real gateway is
 * configured; see PaymentController's sandbox guard.
 */
public record SimulatePaymentRequest(

        @NotNull(message = "transactionId is required")
        UUID transactionId,

        @NotNull(message = "outcome is required")
        PaymentOutcome outcome,

        @Size(max = 500, message = "Failure reason must be at most 500 characters")
        String failureReason
) {
}
