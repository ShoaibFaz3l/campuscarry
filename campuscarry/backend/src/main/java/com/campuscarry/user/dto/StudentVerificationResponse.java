package com.campuscarry.user.dto;

import com.campuscarry.user.entity.VerificationStatus;

import java.time.Instant;
import java.util.UUID;

public record StudentVerificationResponse(
        UUID id,
        String campusName,
        String studentIdDocumentUrl,
        VerificationStatus verificationStatus,
        String rejectionReason,
        Instant submittedAt,
        Instant verifiedAt
) {
}
