package com.campuscarry.request.dto;

import jakarta.validation.constraints.Size;

public record CancelRequestRequest(

        @Size(max = 500, message = "Reason must be at most 500 characters")
        String reason
) {
}
