package com.campuscarry.notification.dto;

import com.campuscarry.notification.entity.NotificationType;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        NotificationType type,
        String title,
        String message,
        String relatedEntityType,
        UUID relatedEntityId,
        boolean read,
        Instant createdAt
) {
}
