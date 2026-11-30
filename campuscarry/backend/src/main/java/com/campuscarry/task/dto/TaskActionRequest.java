package com.campuscarry.task.dto;

import jakarta.validation.constraints.Size;

/** Optional body for lifecycle-transition endpoints — a free-text note recorded in TaskStatusHistory. */
public record TaskActionRequest(

        @Size(max = 500, message = "Note must be at most 500 characters")
        String note
) {
    public static TaskActionRequest empty() {
        return new TaskActionRequest(null);
    }
}
