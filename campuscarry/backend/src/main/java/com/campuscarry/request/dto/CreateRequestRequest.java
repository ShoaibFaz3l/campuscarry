package com.campuscarry.request.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public record CreateRequestRequest(

        @NotNull(message = "Category is required")
        Integer categoryId,

        @NotBlank(message = "Title is required")
        @Size(max = 150, message = "Title must be at most 150 characters")
        String title,

        @NotBlank(message = "Description is required")
        @Size(max = 4000, message = "Description must be at most 4000 characters")
        String description,

        @Size(max = 150, message = "Brand/model must be at most 150 characters")
        String brandModel,

        @NotNull(message = "Maximum item budget is required")
        @DecimalMin(value = "1.00", message = "Maximum item budget must be at least 1.00")
        @Digits(integer = 8, fraction = 2, message = "Maximum item budget has too many digits")
        BigDecimal maxItemBudget,

        @NotNull(message = "Helper reward is required")
        @DecimalMin(value = "0.00", message = "Helper reward cannot be negative")
        @Digits(integer = 8, fraction = 2, message = "Helper reward has too many digits")
        BigDecimal helperReward,

        @Size(max = 150, message = "Preferred shop must be at most 150 characters")
        String preferredShop,

        @NotBlank(message = "Campus handover location is required")
        @Size(max = 255, message = "Campus handover location must be at most 255 characters")
        String campusHandoverLocation,

        @NotNull(message = "Deadline is required")
        @Future(message = "Deadline must be in the future")
        Instant deadline,

        @Size(min = 3, max = 3, message = "Currency must be a 3-letter code")
        String currency,

        String paymentMethod,

        Boolean receiptRequired
) {
    public CreateRequestRequest(
            Integer categoryId,
            String title,
            String description,
            String brandModel,
            BigDecimal maxItemBudget,
            BigDecimal helperReward,
            String preferredShop,
            String campusHandoverLocation,
            Instant deadline,
            String currency
    ) {
        this(categoryId, title, description, brandModel, maxItemBudget, helperReward, preferredShop,
                campusHandoverLocation, deadline, currency, "ONLINE_ESCROW", true);
    }
}
