package com.campuscarry.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * Records every payment event CampusCarry has processed, keyed by the
 * gateway's own event id. {@code gatewayEventId} is unique, so a webhook (or
 * sandbox-simulate call) retried by an at-least-once delivery guarantee is a
 * duplicate-key no-op rather than a double-processed payment — see
 * {@link com.campuscarry.payment.service.PaymentTransactionService#verifyPayment}.
 */
@Entity
@Table(name = "payment_webhook_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
public class PaymentWebhookEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "gateway_event_id", nullable = false, unique = true, length = 150)
    private String gatewayEventId;

    @Column(name = "event_type", nullable = false, length = 60)
    private String eventType;

    /** Raw JSON payload as received, stored verbatim for audit/replay purposes. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private String payload = "{}";

    @Column(name = "processed_at")
    private Instant processedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
