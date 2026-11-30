package com.campuscarry.request.repository;

import com.campuscarry.request.entity.Request;
import com.campuscarry.request.entity.RequestStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RequestRepository extends JpaRepository<Request, UUID>, JpaSpecificationExecutor<Request> {

    @EntityGraph(attributePaths = {"requester", "category", "helper"})
    Optional<Request> findWithAssociationsById(UUID id);

    @EntityGraph(attributePaths = {"requester", "category", "helper"})
    List<Request> findAllByRequesterIdOrderByCreatedAtDesc(UUID requesterId);

    /**
     * The concurrency-safe "first helper wins" claim. A single-statement
     * atomic UPDATE guarded by {@code WHERE status = 'OPEN'} is sufficient on
     * its own — Postgres serializes concurrent UPDATEs to the same row, so
     * whichever transaction commits first flips the status, and every other
     * concurrent transaction's WHERE clause then matches zero rows. No
     * separate pessimistic {@code SELECT ... FOR UPDATE} is needed on top of
     * this; adding one would only add a redundant round trip.
     * <p>
     * {@code clearAutomatically = true} evicts the row from the persistence
     * context so a subsequent {@code findById} re-reads the fresh state
     * rather than returning a stale cached entity.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE requests
            SET status = 'ACCEPTED', helper_id = :helperId, updated_at = NOW()
            WHERE id = :requestId AND status = 'OPEN'
            """, nativeQuery = true)
    int acceptIfOpen(@Param("requestId") UUID requestId, @Param("helperId") UUID helperId);

    /** Used by the scheduler to find OPEN requests whose deadline has passed, so each can be expired + refunded individually. */
    List<Request> findAllByStatusAndDeadlineBefore(RequestStatus status, Instant deadline);

    long countByStatus(RequestStatus status);

    long countByStatusIn(java.util.Collection<RequestStatus> statuses);

    @Query("select coalesce(sum(r.totalAmount), 0) from Request r where r.status = com.campuscarry.request.entity.RequestStatus.COMPLETED")
    java.math.BigDecimal sumTotalAmountForCompleted();
}
