package com.campuscarry.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record WithdrawRequest(
        @NotNull(message = "Withdrawal amount is required")
        @DecimalMin(value = "1.00", message = "Minimum withdrawal amount is ₹1.00")
        BigDecimal amount,

        @NotBlank(message = "Target UPI ID is required")
        String upiId
) {
}
