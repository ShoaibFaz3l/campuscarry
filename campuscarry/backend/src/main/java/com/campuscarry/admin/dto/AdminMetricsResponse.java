package com.campuscarry.admin.dto;

import java.math.BigDecimal;

public record AdminMetricsResponse(
        long totalUsers,
        long activeRequests,
        long completedTasksCount,
        BigDecimal completedVolume,
        long openDisputes,
        long pendingVerifications
) {
}
