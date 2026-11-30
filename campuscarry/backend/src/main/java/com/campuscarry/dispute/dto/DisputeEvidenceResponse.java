package com.campuscarry.dispute.dto;

import java.time.Instant;
import java.util.UUID;

public record DisputeEvidenceResponse(
        UUID id,
        UUID uploadedById,
        String uploadedByName,
        String evidenceUrl,
        String description,
        Instant createdAt
) {
}
