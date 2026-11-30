package com.campuscarry.task.repository;

import com.campuscarry.task.entity.TaskStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TaskStatusHistoryRepository extends JpaRepository<TaskStatusHistory, UUID> {

    List<TaskStatusHistory> findAllByTaskAssignmentIdOrderByCreatedAtAsc(UUID taskAssignmentId);
}
