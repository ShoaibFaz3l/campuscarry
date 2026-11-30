package com.campuscarry.task.entity;

import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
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
 * Created once, right after a helper's acceptance claim succeeds (see
 * {@link com.campuscarry.request.service.RequestService#acceptRequest}).
 * {@code status} is kept identical to the owning {@link Request}'s status
 * for the lifetime of this row — both are always updated together in the
 * same transaction by {@link com.campuscarry.task.service.TaskLifecycleService}.
 * Reuses {@link RequestStatus} rather than a separate enum so the two never
 * drift into incompatible vocabularies.
 */
@Entity
@Table(name = "task_assignments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
public class TaskAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false, updatable = false)
    private Request request;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "helper_id", nullable = false, updatable = false)
    private User helper;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "request_status")
    @Builder.Default
    private RequestStatus status = RequestStatus.ACCEPTED;

    @Column(name = "item_budget_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal itemBudgetAmount;

    @Column(name = "accepted_at", nullable = false)
    @Builder.Default
    private Instant acceptedAt = Instant.now();

    @Column(name = "expected_handover_at")
    private Instant expectedHandoverAt;

    @Column(name = "actual_handover_at")
    private Instant actualHandoverAt;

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

    public boolean isHelper(UUID userId) {
        return helper != null && helper.getId().equals(userId);
    }
}
