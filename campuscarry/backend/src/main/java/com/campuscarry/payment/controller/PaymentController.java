package com.campuscarry.payment.controller;

import com.campuscarry.auth.security.CustomUserDetails;
import com.campuscarry.payment.dto.PaymentSummaryResponse;
import com.campuscarry.payment.dto.PaymentTransactionResponse;
import com.campuscarry.payment.dto.SimulatePaymentRequest;
import com.campuscarry.payment.dto.VerifyRazorpayPaymentRequest;
import com.campuscarry.payment.dto.WebhookEventRequest;
import com.campuscarry.payment.service.PaymentTransactionService;
import com.campuscarry.payment.service.RazorpayPaymentGatewayService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    private final PaymentTransactionService paymentTransactionService;
    private final RazorpayPaymentGatewayService razorpayGateway;

    public PaymentController(PaymentTransactionService paymentTransactionService,
                             RazorpayPaymentGatewayService razorpayGateway) {
        this.paymentTransactionService = paymentTransactionService;
        this.razorpayGateway = razorpayGateway;
    }

    /**
     * Verifies payment signature sent by frontend after user completes Razorpay Checkout.
     */
    @PostMapping("/verify-razorpay")
    public ResponseEntity<PaymentTransactionResponse> verifyRazorpay(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody VerifyRazorpayPaymentRequest request) {
        log.info("Received Razorpay payment verification request for order {}", request.razorpayOrderId());
        return ResponseEntity.ok(paymentTransactionService.verifyRazorpayPayment(principal.getId(), request));
    }

    /**
     * Dedicated endpoint for Razorpay webhook notifications.
     */
    @PostMapping("/webhook/razorpay")
    public ResponseEntity<Void> razorpayWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        log.info("Received Razorpay Webhook notification");
        try {
            if (signature != null && !razorpayGateway.verifyWebhookSignature(rawPayload, signature)) {
                log.warn("Invalid Razorpay Webhook signature");
                return ResponseEntity.status(400).build();
            }
            log.info("Razorpay Webhook signature verified successfully");
        } catch (Exception ex) {
            log.error("Failed to process Razorpay Webhook", ex);
        }
        return ResponseEntity.ok().build();
    }

    /**
     * Public gateway webhook endpoint (legacy / sandbox fallback).
     */
    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(@Valid @RequestBody WebhookEventRequest event) {
        try {
            paymentTransactionService.verifyPayment(event);
        } catch (Exception ex) {
            log.error("Failed to process payment webhook event {}", event.gatewayEventId(), ex);
        }
        return ResponseEntity.ok().build();
    }

    /**
     * Dev-only sandbox equivalent of a gateway webhook.
     */
    @PostMapping("/sandbox/simulate")
    public ResponseEntity<PaymentTransactionResponse> simulate(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody SimulatePaymentRequest request) {
        return ResponseEntity.ok(paymentTransactionService.simulate(principal.getId(), request));
    }

    /**
     * Returns payment summary and transaction history for the authenticated user (powers /payments page).
     */
    @GetMapping("/summary")
    public ResponseEntity<PaymentSummaryResponse> summary(@AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(paymentTransactionService.getPaymentSummary(principal.getId()));
    }

    /** {@code role=requester} (default) or {@code role=helper} — powers MyTasksPage's escrow summaries. */
    @GetMapping("/mine")
    public ResponseEntity<List<PaymentTransactionResponse>> mine(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(defaultValue = "requester") String role) {
        List<PaymentTransactionResponse> transactions = "helper".equalsIgnoreCase(role)
                ? paymentTransactionService.getMyTransactionsAsHelper(principal.getId())
                : paymentTransactionService.getMyTransactionsAsRequester(principal.getId());
        return ResponseEntity.ok(transactions);
    }

    /**
     * Withdraws funds from helper wallet to their UPI ID via RazorpayX Payout.
     */
    @PostMapping("/withdraw")
    public ResponseEntity<com.campuscarry.payment.dto.WalletWithdrawalResponse> withdraw(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody com.campuscarry.payment.dto.WithdrawRequest request) {
        log.info("Processing withdrawal of ₹{} for user {}", request.amount(), principal.getId());
        return ResponseEntity.ok(paymentTransactionService.withdrawWallet(principal.getId(), request.amount(), request.upiId()));
    }

    /**
     * Returns history of wallet withdrawals for current user.
     */
    @GetMapping("/withdrawals")
    public ResponseEntity<List<com.campuscarry.payment.dto.WalletWithdrawalResponse>> withdrawals(
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(paymentTransactionService.getUserWithdrawals(principal.getId()));
    }
}
