package com.campuscarry.payment.repository;

import com.campuscarry.payment.entity.PaymentWebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentWebhookEventRepository extends JpaRepository<PaymentWebhookEvent, UUID> {

    boolean existsByGatewayEventId(String gatewayEventId);

    Optional<PaymentWebhookEvent> findByGatewayEventId(String gatewayEventId);
}
