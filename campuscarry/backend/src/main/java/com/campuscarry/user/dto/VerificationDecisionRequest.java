package com.campuscarry.user.dto;

import com.campuscarry.user.entity.VerificationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VerificationDecisionRequest(

        @NotNull(message = "Decision is required")
        VerificationStatus decision,

        @Size(max = 500, message = "Rejection reason must be at most 500 characters")
        String rejectionReason
) {
}
