package com.campuscarry.request.entity;

import com.campuscarry.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * The core marketplace listing. {@code version} backs JPA optimistic locking
 * for ordinary field updates (edits, cancellation); the concurrency-critical
 * "first helper to accept wins" path deliberately bypasses it in favor of a
 * single atomic {@code UPDATE ... WHERE status = 'OPEN'} — see
 * {@link com.campuscarry.request.repository.RequestRepository#acceptIfOpen}.
 */
@Entity
@Table(name = "requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
public class Request {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String description;

    @Column(name = "brand_model", length = 150)
    private String brandModel;

    @Column(name = "max_item_budget", nullable = false, precision = 10, scale = 2)
    private BigDecimal maxItemBudget;

    @Column(name = "helper_reward", nullable = false, precision = 10, scale = 2)
    private BigDecimal helperReward;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "currency", nullable = false, length = 3)
    @Builder.Default
    private String currency = "INR";

    @Column(name = "preferred_shop", length = 150)
    private String preferredShop;

    @Column(name = "campus_handover_location", nullable = false, length = 255)
    private String campusHandoverLocation;

    @Column(name = "deadline")
    private Instant deadline;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "request_status")
    @Builder.Default
    private RequestStatus status = RequestStatus.PENDING_PAYMENT;

    @Column(name = "payment_method", nullable = false, length = 50)
    @Builder.Default
    private String paymentMethod = "ONLINE_ESCROW";

    @Column(name = "receipt_required", nullable = false)
    @Builder.Default
    private boolean receiptRequired = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "helper_id")
    private User helper;

    /** Points at the current/most-recent escrow transaction for this request; see PaymentTransactionService. */
    @Column(name = "escrow_payment_id")
    private UUID escrowPaymentId;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    @Version
    @Column(name = "version", nullable = false)
    @Builder.Default
    private int version = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public boolean isRequestedBy(UUID userId) {
        return requester != null && requester.getId().equals(userId);
    }
}
