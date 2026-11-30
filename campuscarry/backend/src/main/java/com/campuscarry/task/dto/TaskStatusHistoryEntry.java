package com.campuscarry.task.dto;

import com.campuscarry.request.entity.RequestStatus;

import java.time.Instant;

public record TaskStatusHistoryEntry(
        RequestStatus fromStatus,
        RequestStatus toStatus,
        String changedByName,
        String note,
        Instant createdAt
) {
}
