package com.campuscarry.dispute.repository;

import com.campuscarry.dispute.entity.Dispute;
import com.campuscarry.dispute.entity.DisputeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DisputeRepository extends JpaRepository<Dispute, UUID> {

    @EntityGraph(attributePaths = {"task", "task.request", "task.request.requester", "task.helper", "raisedBy", "againstUser"})
    Page<Dispute> findAllByStatus(DisputeStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"task", "task.request", "task.request.requester", "task.helper", "raisedBy", "againstUser"})
    Optional<Dispute> findWithAssociationsById(UUID id);

    boolean existsByTaskIdAndStatusIn(UUID taskId, java.util.Collection<DisputeStatus> statuses);

    long countByStatusIn(java.util.Collection<DisputeStatus> statuses);
}
