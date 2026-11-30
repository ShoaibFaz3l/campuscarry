package com.campuscarry.dispute.dto;

import com.campuscarry.dispute.entity.DisputeResolution;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveDisputeRequest(

        @NotNull(message = "Resolution action is required")
        DisputeResolution resolution,

        @Size(max = 1000, message = "Notes must be at most 1000 characters")
        String notes,

        /** Required, and must sum to the task's total amount, only when resolution == SPLIT. */
        @DecimalMin(value = "0.00", message = "Helper amount cannot be negative")
        java.math.BigDecimal splitHelperAmount,

        @DecimalMin(value = "0.00", message = "Requester amount cannot be negative")
        java.math.BigDecimal splitRequesterAmount
) {
}
