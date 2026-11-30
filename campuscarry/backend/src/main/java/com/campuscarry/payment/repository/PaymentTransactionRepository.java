package com.campuscarry.payment.repository;

import com.campuscarry.payment.entity.EscrowStatus;
import com.campuscarry.payment.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {

    Optional<PaymentTransaction> findByGatewayOrderId(String gatewayOrderId);

    /**
     * The one "live" (non-FAILED) transaction for a request, matching the
     * partial unique index {@code uq_payment_transactions_live_per_request}.
     * A request can have at most one of these at a time.
     */
    Optional<PaymentTransaction> findFirstByRequestIdAndEscrowStatusNot(UUID requestId, EscrowStatus excludedStatus);

    List<PaymentTransaction> findAllByRequesterIdOrderByCreatedAtDesc(UUID requesterId);

    List<PaymentTransaction> findAllByHelperIdOrderByCreatedAtDesc(UUID helperId);
}
