package com.campuscarry.chat.dto;

import jakarta.validation.constraints.Size;

/**
 * Body for {@code POST /tasks/{id}/chat/messages}. Either {@code content} or
 * {@code attachmentUrl} (or both) must be present — enforced in
 * ChatService rather than with a class-level bean-validation constraint, so
 * the error message can be specific.
 */
public record SendMessageRequest(

        @Size(max = 4000, message = "Message must be at most 4000 characters")
        String content,

        String attachmentUrl
) {
}
