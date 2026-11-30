package com.campuscarry.user.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * All fields are optional (nullable) — only non-null fields are applied.
 * Email is intentionally not updatable here; that flow requires a separate
 * re-verification step and is out of scope for this endpoint.
 */
public record UpdateProfileRequest(

        @Size(max = 150, message = "Full name must be at most 150 characters")
        String fullName,

        @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "Phone must be a valid number")
        String phone,

        @Size(max = 100, message = "Campus id must be at most 100 characters")
        String campusId,

        String avatarUrl,

        @Size(max = 100, message = "UPI ID must be at most 100 characters")
        String upiId,

        @Size(max = 50, message = "Bank account number must be at most 50 characters")
        String bankAccountNumber,

        @Size(max = 20, message = "Bank IFSC must be at most 20 characters")
        String bankIfsc,

        @Size(max = 150, message = "Account holder name must be at most 150 characters")
        String accountHolderName,

        Boolean autoPayoutEnabled
) {
}
