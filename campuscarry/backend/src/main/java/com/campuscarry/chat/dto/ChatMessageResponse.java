package com.campuscarry.chat.dto;

import com.campuscarry.chat.entity.MessageType;

import java.time.Instant;
import java.util.UUID;

public record ChatMessageResponse(
        UUID id,
        UUID senderId,
        String senderName,
        MessageType messageType,
        String content,
        String attachmentUrl,
        Instant createdAt
) {
}
