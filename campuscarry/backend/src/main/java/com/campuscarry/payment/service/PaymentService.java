package com.campuscarry.payment.service;

import com.campuscarry.payment.dto.WebhookEventRequest;
import com.campuscarry.payment.entity.PaymentTransaction;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Escrow payment contract. A production implementation would swap
 * {@link SandboxPaymentGatewayService} for a real Razorpay/Cashfree client
 * inside {@link PaymentTransactionService} without changing this interface
 * or any caller.
 * <p>
 * Note on naming: the spec calls the id parameter of
 * {@code releaseEscrowToHelper}/{@code refundEscrowToRequester} "taskId" —
 * in this schema a task's identity is 1:1 with its originating request (one
 * {@code TaskAssignment} per {@code Request}), so both methods key off
 * {@code requestId} directly rather than a separate task-assignment id.
 */
public interface PaymentService {

    /**
     * Creates (or idempotently reuses) an INITIATED escrow order for a
     * request's total amount. Called at checkout, before the requester has
     * actually paid.
     */
    PaymentTransaction createEscrowOrder(UUID requestId, BigDecimal amount);

    /**
     * Processes a payment confirmation/failure event from the gateway (or
     * sandbox simulator). Idempotent on {@code event.gatewayEventId()} — a
     * duplicate delivery is a no-op.
     */
    void verifyPayment(WebhookEventRequest event);

    /** Releases a HELD_IN_ESCROW transaction's full total_amount to the assigned helper's wallet. */
    void releaseEscrowToHelper(UUID requestId);

    /** Refunds a HELD_IN_ESCROW transaction's full total_amount back to the requester. */
    void refundEscrowToRequester(UUID requestId, String reason);

    /** Freezes a HELD_IN_ESCROW transaction (moves it to DISPUTED) so neither release nor refund can proceed until a dispute is resolved. */
    void freezeEscrowForDispute(UUID requestId);

    /** Resolves a DISPUTED transaction by splitting the held amount between the helper's wallet and a requester refund. */
    void splitEscrow(UUID requestId, java.math.BigDecimal helperAmount, java.math.BigDecimal requesterRefundAmount, String reason);
}
