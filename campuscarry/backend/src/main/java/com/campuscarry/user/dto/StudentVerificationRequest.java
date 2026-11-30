package com.campuscarry.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StudentVerificationRequest(

        @NotBlank(message = "Campus name is required")
        @Size(max = 150, message = "Campus name must be at most 150 characters")
        String campusName
) {
}
