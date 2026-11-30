package com.campuscarry.payment.service;

import com.campuscarry.common.exception.ForbiddenException;
import com.campuscarry.common.exception.ResourceNotFoundException;
import com.campuscarry.payment.dto.CheckoutResponse;
import com.campuscarry.payment.dto.PaymentOutcome;
import com.campuscarry.payment.dto.PaymentTransactionResponse;
import com.campuscarry.payment.dto.SimulatePaymentRequest;
import com.campuscarry.payment.dto.WebhookEventRequest;
import com.campuscarry.payment.entity.EscrowStatus;
import com.campuscarry.payment.entity.PaymentTransaction;
import com.campuscarry.payment.entity.PaymentWebhookEvent;
import com.campuscarry.payment.exception.CheckoutNotAllowedException;
import com.campuscarry.payment.exception.InvalidEscrowStateException;
import com.campuscarry.payment.dto.WalletWithdrawalResponse;
import com.campuscarry.payment.entity.WalletWithdrawal;
import com.campuscarry.payment.repository.WalletWithdrawalRepository;
import com.campuscarry.payment.exception.PaymentTransactionNotFoundException;
import com.campuscarry.payment.repository.PaymentTransactionRepository;
import com.campuscarry.payment.repository.PaymentWebhookEventRepository;
import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
import com.campuscarry.request.repository.RequestRepository;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentTransactionService implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentTransactionService.class);

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PaymentWebhookEventRepository webhookEventRepository;
    private final RequestRepository requestRepository;
    private final UserRepository userRepository;
    private final RazorpayPaymentGatewayService razorpayGateway;
    private final RazorpayXPayoutService razorpayXPayoutService;
    private final WalletWithdrawalRepository walletWithdrawalRepository;

    public PaymentTransactionService(PaymentTransactionRepository paymentTransactionRepository,
                                      PaymentWebhookEventRepository webhookEventRepository,
                                      RequestRepository requestRepository,
                                      UserRepository userRepository,
                                      RazorpayPaymentGatewayService razorpayGateway,
                                      RazorpayXPayoutService razorpayXPayoutService,
                                      WalletWithdrawalRepository walletWithdrawalRepository) {
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.webhookEventRepository = webhookEventRepository;
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.razorpayGateway = razorpayGateway;
        this.razorpayXPayoutService = razorpayXPayoutService;
        this.walletWithdrawalRepository = walletWithdrawalRepository;
    }

    // --- Orchestration entry point used by RequestController's /checkout endpoint ---

    @Transactional
    public CheckoutResponse checkout(UUID requestId, UUID requesterId) {
        Request request = requestRepository.findWithAssociationsById(requestId)
                .orElseThrow(() -> ResourceNotFoundException.of("Request", requestId));

        if (!request.isRequestedBy(requesterId)) {
            throw new ForbiddenException("Only the requester can check out this request.");
        }
        if (request.getStatus() != RequestStatus.PENDING_PAYMENT) {
            throw new CheckoutNotAllowedException(request.getStatus());
        }

        PaymentTransaction txn = createEscrowOrder(requestId, request.getTotalAmount());
        long amountInPaise = txn.getTotalAmount().multiply(BigDecimal.valueOf(100)).longValue();

        return new CheckoutResponse(
                txn.getId(),
                requestId,
                txn.getGatewayOrderId(),
                razorpayGateway.getKeyId(),
                txn.getItemAmount(),
                txn.getRewardAmount(),
                txn.getTotalAmount(),
                amountInPaise,
                txn.getCurrency(),
                txn.getEscrowStatus(),
                razorpayGateway.isRazorpayConfigured(),
                txn.getProvider()
        );
    }

    @Override
    @Transactional
    public PaymentTransaction createEscrowOrder(UUID requestId, BigDecimal amount) {
        // Idempotent: reuse an existing non-terminal-failed transaction rather
        // than minting a new gateway order every time the checkout modal reopens.
        var existing = paymentTransactionRepository.findFirstByRequestIdAndEscrowStatusNot(requestId, EscrowStatus.FAILED);
        if (existing.isPresent()) {
            return existing.get();
        }

        Request request = requestRepository.findWithAssociationsById(requestId)
                .orElseThrow(() -> ResourceNotFoundException.of("Request", requestId));

        var orderResult = razorpayGateway.createOrder(amount, request.getCurrency(), requestId.toString());

        PaymentTransaction txn = PaymentTransaction.builder()
                .request(request)
                .requester(request.getRequester())
                .itemAmount(request.getMaxItemBudget())
                .rewardAmount(request.getHelperReward())
                .totalAmount(amount)
                .currency(request.getCurrency())
                .escrowStatus(EscrowStatus.INITIATED)
                .gatewayOrderId(orderResult.gatewayOrderId())
                .provider(orderResult.provider())
                .build();

        PaymentTransaction saved = paymentTransactionRepository.save(txn);

        request.setEscrowPaymentId(saved.getId());
        requestRepository.save(request);

        return saved;
    }

    /** Called by RequestService right after a helper's atomic claim succeeds, so the escrow row knows its release target. */
    @Transactional
    public void attachHelperToEscrow(UUID requestId, User helper) {
        paymentTransactionRepository.findFirstByRequestIdAndEscrowStatusNot(requestId, EscrowStatus.FAILED)
                .ifPresent(txn -> {
                    txn.setHelper(helper);
                    paymentTransactionRepository.save(txn);
                });
    }

    // --- Sandbox simulator: the CheckoutModal's Success/Fail buttons call this ---

    @Transactional
    public PaymentTransactionResponse simulate(UUID actingUserId, SimulatePaymentRequest request) {
        PaymentTransaction txn = paymentTransactionRepository.findById(request.transactionId())
                .orElseThrow(() -> new PaymentTransactionNotFoundException(request.transactionId()));

        if (!txn.getRequester().getId().equals(actingUserId)) {
            throw new ForbiddenException("Only the requester who initiated this checkout can simulate its outcome.");
        }

        String gatewayPaymentId = request.outcome() == PaymentOutcome.SUCCESS
                ? "sandbox_pay_" + UUID.randomUUID()
                : null;

        WebhookEventRequest event = new WebhookEventRequest(
                "sandbox_evt_" + UUID.randomUUID(),
                txn.getGatewayOrderId(),
                gatewayPaymentId,
                request.outcome(),
                request.failureReason()
        );

        verifyPayment(event);

        PaymentTransaction refreshed = paymentTransactionRepository.findById(txn.getId())
                .orElseThrow(() -> new PaymentTransactionNotFoundException(txn.getId()));
        return toResponse(refreshed);
    }

    // --- Real Razorpay Payment Verification ---

    @Transactional
    public PaymentTransactionResponse verifyRazorpayPayment(UUID actingUserId, com.campuscarry.payment.dto.VerifyRazorpayPaymentRequest request) {
        PaymentTransaction txn = paymentTransactionRepository.findById(request.transactionId())
                .orElseThrow(() -> new PaymentTransactionNotFoundException(request.transactionId()));

        if (!txn.getRequester().getId().equals(actingUserId)) {
            throw new ForbiddenException("Only the requester who initiated this checkout can verify its payment.");
        }

        // Idempotency: If already held in escrow, return current state safely
        if (txn.getEscrowStatus() == EscrowStatus.HELD_IN_ESCROW) {
            log.info("Payment transaction {} is already HELD_IN_ESCROW; returning idempotent response.", txn.getId());
            return toResponse(txn);
        }

        // Verify HMAC-SHA256 signature
        boolean isValid = razorpayGateway.verifyPaymentSignature(
                request.razorpayOrderId(),
                request.razorpayPaymentId(),
                request.razorpaySignature()
        );

        if (!isValid) {
            txn.setEscrowStatus(EscrowStatus.FAILED);
            txn.setFailureReason("Razorpay signature verification failed.");
            paymentTransactionRepository.save(txn);
            throw new IllegalArgumentException("Razorpay payment signature verification failed. Transaction marked as failed.");
        }

        // Mark as held in escrow
        txn.setEscrowStatus(EscrowStatus.HELD_IN_ESCROW);
        txn.setHeldAt(Instant.now());
        txn.setGatewayPaymentId(request.razorpayPaymentId());
        txn.setGatewaySignature(request.razorpaySignature());
        txn.setProvider("RAZORPAY");
        PaymentTransaction saved = paymentTransactionRepository.save(txn);

        // Update Request status to OPEN
        Request req = txn.getRequest();
        if (req.getStatus() == RequestStatus.PENDING_PAYMENT) {
            req.setStatus(RequestStatus.OPEN);
            requestRepository.save(req);
        }

        log.info("Successfully verified Razorpay payment {} for order {} (Request ID: {})",
                request.razorpayPaymentId(), request.razorpayOrderId(), req.getId());

        return toResponse(saved);
    }

    // --- Webhook / payment confirmation processing (shared by the sandbox simulator and the real webhook endpoint) ---

    @Override
    @Transactional
    public void verifyPayment(WebhookEventRequest event) {
        if (webhookEventRepository.existsByGatewayEventId(event.gatewayEventId())) {
            log.info("Ignoring duplicate payment event {}", event.gatewayEventId());
            return;
        }

        PaymentTransaction txn = paymentTransactionRepository.findByGatewayOrderId(event.gatewayOrderId())
                .orElseThrow(() -> PaymentTransactionNotFoundException.forGatewayOrder(event.gatewayOrderId()));

        webhookEventRepository.save(PaymentWebhookEvent.builder()
                .gatewayEventId(event.gatewayEventId())
                .eventType(event.outcome() == PaymentOutcome.SUCCESS ? "PAYMENT_SUCCEEDED" : "PAYMENT_FAILED")
                .payload(toJsonPayload(event))
                .processedAt(Instant.now())
                .build());

        // Already-terminal transactions are left untouched — this event is
        // stale or arrived after the state has already moved on.
        if (txn.getEscrowStatus() == EscrowStatus.HELD_IN_ESCROW || txn.getEscrowStatus() == EscrowStatus.FAILED) {
            log.info("Payment transaction {} already in terminal-for-this-event state {}; ignoring event {}",
                    txn.getId(), txn.getEscrowStatus(), event.gatewayEventId());
            return;
        }

        if (event.outcome() == PaymentOutcome.SUCCESS) {
            txn.setEscrowStatus(EscrowStatus.HELD_IN_ESCROW);
            txn.setHeldAt(Instant.now());
            txn.setGatewayPaymentId(event.gatewayPaymentId());
            paymentTransactionRepository.save(txn);

            Request request = txn.getRequest();
            if (request.getStatus() == RequestStatus.PENDING_PAYMENT) {
                request.setStatus(RequestStatus.OPEN);
                requestRepository.save(request);
            }
        } else {
            txn.setEscrowStatus(EscrowStatus.FAILED);
            txn.setFailureReason(event.failureReason());
            paymentTransactionRepository.save(txn);
            // Request stays PENDING_PAYMENT — the requester can retry checkout.
        }
    }

    // --- Release / refund (called by TaskLifecycleService and the expiration scheduler) ---

    @Override
    @Transactional
    public void releaseEscrowToHelper(UUID requestId) {
        PaymentTransaction txn = paymentTransactionRepository.findFirstByRequestIdAndEscrowStatusNot(requestId, EscrowStatus.FAILED)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No escrow transaction found for request " + requestId + "."));

        if (txn.getEscrowStatus() != EscrowStatus.HELD_IN_ESCROW && txn.getEscrowStatus() != EscrowStatus.DISPUTED) {
            throw new InvalidEscrowStateException(txn.getEscrowStatus(), "released to the helper");
        }
        if (txn.getHelper() == null) {
            throw new IllegalStateException(
                    "Payment transaction " + txn.getId() + " has no assigned helper to release funds to.");
        }

        txn.setEscrowStatus(EscrowStatus.RELEASED_TO_HELPER);
        txn.setReleasedAt(Instant.now());
        paymentTransactionRepository.save(txn);

        User helper = userRepository.findById(txn.getHelper().getId())
                .orElseThrow(() -> ResourceNotFoundException.of("User", txn.getHelper().getId()));
        helper.setWalletBalance(helper.getWalletBalance().add(txn.getTotalAmount()));
        userRepository.save(helper);

        // If helper has a UPI ID and auto payout is enabled, trigger real UPI Payout!
        if (helper.getUpiId() != null && !helper.getUpiId().trim().isEmpty() && helper.isAutoPayoutEnabled()) {
            var payout = razorpayXPayoutService.processUpiPayout(
                    helper.getUpiId(),
                    txn.getTotalAmount(),
                    "req_" + requestId,
                    "CampusCarry Handover Payout"
            );
            txn.setPayoutId(payout.payoutId());
            txn.setPayoutStatus(payout.status());
            txn.setPayoutUpiId(helper.getUpiId());
            txn.setPayoutAt(Instant.now());
            paymentTransactionRepository.save(txn);
        }

        log.info("Released {} {} to helper {} for request {} (Payout Status: {})",
                txn.getTotalAmount(), txn.getCurrency(), helper.getId(), requestId, txn.getPayoutStatus());
    }

    @Override
    @Transactional
    public void refundEscrowToRequester(UUID requestId, String reason) {
        var maybeTxn = paymentTransactionRepository.findFirstByRequestIdAndEscrowStatusNot(requestId, EscrowStatus.FAILED);
        if (maybeTxn.isEmpty()) {
            // Nothing was ever paid for this request (e.g. cancelled while still PENDING_PAYMENT) — nothing to refund.
            return;
        }

        PaymentTransaction txn = maybeTxn.get();

        if (txn.getEscrowStatus() == EscrowStatus.INITIATED) {
            // Payment was never confirmed, so there are no funds held — just close out the attempt.
            txn.setEscrowStatus(EscrowStatus.FAILED);
            txn.setFailureReason("Cancelled before payment was confirmed.");
            paymentTransactionRepository.save(txn);
            return;
        }

        if (txn.getEscrowStatus() != EscrowStatus.HELD_IN_ESCROW && txn.getEscrowStatus() != EscrowStatus.DISPUTED) {
            throw new InvalidEscrowStateException(txn.getEscrowStatus(), "refunded to the requester");
        }

        txn.setEscrowStatus(EscrowStatus.REFUNDED_TO_REQUESTER);
        txn.setRefundedAt(Instant.now());
        txn.setFailureReason(reason);
        paymentTransactionRepository.save(txn);

        // Credit requester's wallet instantly with refunded funds
        User requester = userRepository.findById(txn.getRequester().getId())
                .orElse(txn.getRequester());
        requester.setWalletBalance(requester.getWalletBalance().add(txn.getTotalAmount()));
        userRepository.save(requester);

        log.info("Refunded {} {} to requester {} wallet for request {} ({})",
                txn.getTotalAmount(), txn.getCurrency(), requester.getId(), requestId, reason);
    }

    /** Called by DisputeService when a dispute is raised — blocks both release and refund until an admin resolves it. */
    @Override
    @Transactional
    public void freezeEscrowForDispute(UUID requestId) {
        PaymentTransaction txn = paymentTransactionRepository.findFirstByRequestIdAndEscrowStatusNot(requestId, EscrowStatus.FAILED)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No escrow transaction found for request " + requestId + "."));

        if (txn.getEscrowStatus() != EscrowStatus.HELD_IN_ESCROW) {
            throw new InvalidEscrowStateException(txn.getEscrowStatus(), "frozen for a dispute");
        }

        txn.setEscrowStatus(EscrowStatus.DISPUTED);
        paymentTransactionRepository.save(txn);
    }

    @Override
    @Transactional
    public void splitEscrow(UUID requestId, BigDecimal helperAmount, BigDecimal requesterRefundAmount, String reason) {
        PaymentTransaction txn = paymentTransactionRepository.findFirstByRequestIdAndEscrowStatusNot(requestId, EscrowStatus.FAILED)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No escrow transaction found for request " + requestId + "."));

        if (txn.getEscrowStatus() != EscrowStatus.HELD_IN_ESCROW && txn.getEscrowStatus() != EscrowStatus.DISPUTED) {
            throw new InvalidEscrowStateException(txn.getEscrowStatus(), "split");
        }
        if (txn.getHelper() == null) {
            throw new IllegalStateException(
                    "Payment transaction " + txn.getId() + " has no assigned helper to split funds with.");
        }

        txn.setEscrowStatus(EscrowStatus.SPLIT_SETTLED);
        txn.setReleasedAt(Instant.now());
        txn.setRefundedAt(Instant.now());
        txn.setFailureReason(reason);
        paymentTransactionRepository.save(txn);

        if (helperAmount.compareTo(BigDecimal.ZERO) > 0) {
            User helper = userRepository.findById(txn.getHelper().getId())
                    .orElseThrow(() -> ResourceNotFoundException.of("User", txn.getHelper().getId()));
            helper.setWalletBalance(helper.getWalletBalance().add(helperAmount));
            userRepository.save(helper);
        }
        if (requesterRefundAmount.compareTo(BigDecimal.ZERO) > 0) {
            User requester = userRepository.findById(txn.getRequester().getId())
                    .orElseThrow(() -> ResourceNotFoundException.of("User", txn.getRequester().getId()));
            requester.setWalletBalance(requester.getWalletBalance().add(requesterRefundAmount));
            userRepository.save(requester);
        }

        log.info("Split escrow for request {}: {} {} to helper, {} {} refunded to requester ({})",
                requestId, helperAmount, txn.getCurrency(), requesterRefundAmount, txn.getCurrency(), reason);
    }

    // --- Read helpers ---

    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> getMyTransactionsAsRequester(UUID requesterId) {
        return paymentTransactionRepository.findAllByRequesterIdOrderByCreatedAtDesc(requesterId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> getMyTransactionsAsHelper(UUID helperId) {
        return paymentTransactionRepository.findAllByHelperIdOrderByCreatedAtDesc(helperId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public com.campuscarry.payment.dto.PaymentSummaryResponse getPaymentSummary(UUID userId) {
        List<PaymentTransactionResponse> requesterTxns = getMyTransactionsAsRequester(userId);
        List<PaymentTransactionResponse> helperTxns = getMyTransactionsAsHelper(userId);

        BigDecimal pending = requesterTxns.stream()
                .filter(t -> t.escrowStatus() == EscrowStatus.INITIATED)
                .map(PaymentTransactionResponse::totalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal paid = requesterTxns.stream()
                .filter(t -> t.escrowStatus() == EscrowStatus.HELD_IN_ESCROW || t.escrowStatus() == EscrowStatus.RELEASED_TO_HELPER || t.escrowStatus() == EscrowStatus.SPLIT_SETTLED)
                .map(PaymentTransactionResponse::totalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal protectedInEscrow = requesterTxns.stream()
                .filter(t -> t.escrowStatus() == EscrowStatus.HELD_IN_ESCROW || t.escrowStatus() == EscrowStatus.DISPUTED)
                .map(PaymentTransactionResponse::totalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal refunds = requesterTxns.stream()
                .filter(t -> t.escrowStatus() == EscrowStatus.REFUNDED_TO_REQUESTER)
                .map(PaymentTransactionResponse::totalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Combine requester and helper transactions for complete ledger display
        java.util.Map<UUID, PaymentTransactionResponse> combinedMap = new java.util.LinkedHashMap<>();
        requesterTxns.forEach(t -> combinedMap.put(t.id(), t));
        helperTxns.forEach(t -> combinedMap.putIfAbsent(t.id(), t));

        List<PaymentTransactionResponse> allTxns = combinedMap.values().stream()
                .sorted((a, b) -> b.createdAt().compareTo(a.createdAt()))
                .toList();

        return new com.campuscarry.payment.dto.PaymentSummaryResponse(
                pending,
                paid,
                protectedInEscrow,
                refunds,
                razorpayGateway.isRazorpayConfigured(),
                allTxns
        );
    }

    public PaymentTransactionResponse toResponse(PaymentTransaction txn) {
        return new PaymentTransactionResponse(
                txn.getId(),
                txn.getRequest().getId(),
                txn.getRequest().getTitle(),
                txn.getItemAmount(),
                txn.getRewardAmount(),
                txn.getTotalAmount(),
                txn.getCurrency(),
                txn.getEscrowStatus(),
                txn.getGatewayOrderId(),
                txn.getGatewayPaymentId(),
                txn.getGatewaySignature(),
                txn.getProvider() != null ? txn.getProvider() : "RAZORPAY",
                txn.getFailureReason(),
                txn.getHeldAt(),
                txn.getReleasedAt(),
                txn.getRefundedAt(),
                txn.getPayoutId(),
                txn.getPayoutStatus() != null ? txn.getPayoutStatus() : "NONE",
                txn.getPayoutUpiId(),
                txn.getCreatedAt()
        );
    }

    @Transactional
    public WalletWithdrawalResponse withdrawWallet(UUID userId, BigDecimal amount, String upiId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));

        if (user.getWalletBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient wallet balance for withdrawal. Current balance: " + user.getWalletBalance());
        }

        user.setWalletBalance(user.getWalletBalance().subtract(amount));
        userRepository.save(user);

        String targetUpi = (upiId != null && !upiId.trim().isEmpty()) ? upiId.trim() : user.getUpiId();
        if (targetUpi == null || targetUpi.trim().isEmpty()) {
            throw new IllegalArgumentException("Please provide a valid UPI ID for withdrawal.");
        }

        var payout = razorpayXPayoutService.processUpiPayout(
                targetUpi,
                amount,
                "wdr_" + UUID.randomUUID().toString().substring(0, 8),
                "CampusCarry Wallet Withdrawal"
        );

        WalletWithdrawal withdrawal = WalletWithdrawal.builder()
                .user(user)
                .amount(amount)
                .currency("INR")
                .payoutId(payout.payoutId())
                .payoutMode("UPI")
                .targetUpiId(targetUpi)
                .status(payout.status() != null ? payout.status() : "PROCESSED")
                .failureReason(payout.failureReason())
                .processedAt(Instant.now())
                .build();

        WalletWithdrawal saved = walletWithdrawalRepository.save(withdrawal);
        return toWithdrawalResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<WalletWithdrawalResponse> getUserWithdrawals(UUID userId) {
        return walletWithdrawalRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toWithdrawalResponse)
                .toList();
    }

    private WalletWithdrawalResponse toWithdrawalResponse(WalletWithdrawal w) {
        return new WalletWithdrawalResponse(
                w.getId(),
                w.getAmount(),
                w.getCurrency(),
                w.getPayoutId(),
                w.getPayoutMode(),
                w.getTargetUpiId(),
                w.getStatus(),
                w.getFailureReason(),
                w.getCreatedAt(),
                w.getProcessedAt()
        );
    }

    private String toJsonPayload(WebhookEventRequest event) {
        return """
                {"gatewayEventId":"%s","gatewayOrderId":"%s","gatewayPaymentId":%s,"outcome":"%s"}"""
                .formatted(
                        event.gatewayEventId(),
                        event.gatewayOrderId(),
                        event.gatewayPaymentId() != null ? "\"" + event.gatewayPaymentId() + "\"" : "null",
                        event.outcome()
                );
    }
}
