package com.campuscarry.dispute.dto;

import com.campuscarry.dispute.entity.DisputeReason;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RaiseDisputeRequest(

        @NotNull(message = "Reason is required")
        DisputeReason reason,

        @NotBlank(message = "Description is required")
        @Size(max = 2000, message = "Description must be at most 2000 characters")
        String description
) {
}
