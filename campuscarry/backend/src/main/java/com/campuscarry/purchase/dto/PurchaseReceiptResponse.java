package com.campuscarry.purchase.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PurchaseReceiptResponse(
        UUID id,
        UUID requestId,
        String receiptImageUrl,
        String productPhotoUrl,
        BigDecimal actualAmount,
        BigDecimal maxItemBudget,
        String shopName,
        Instant purchasedAt,
        Instant uploadedAt
) {
}
