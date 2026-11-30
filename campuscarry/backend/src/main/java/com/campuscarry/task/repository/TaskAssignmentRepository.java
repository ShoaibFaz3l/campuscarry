package com.campuscarry.task.repository;

import com.campuscarry.task.entity.TaskAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskAssignmentRepository extends JpaRepository<TaskAssignment, UUID> {

    @EntityGraph(attributePaths = {"request", "request.requester", "request.category", "helper"})
    Optional<TaskAssignment> findFirstByRequestIdOrderByCreatedAtDesc(UUID requestId);

    @EntityGraph(attributePaths = {"request", "request.requester", "request.category", "helper"})
    List<TaskAssignment> findAllByHelperIdOrderByCreatedAtDesc(UUID helperId);
}
