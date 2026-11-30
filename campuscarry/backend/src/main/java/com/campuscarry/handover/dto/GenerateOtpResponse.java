package com.campuscarry.handover.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * {@code otpCode} is the plaintext 6-digit code, returned exactly once —
 * only to the requester who generated it, only in this response. It is
 * never persisted (only its BCrypt hash is stored) and never returned by
 * any other endpoint; the helper must be told the code in person by the
 * requester, which is the whole point of a handover OTP.
 */
public record GenerateOtpResponse(
        UUID otpId,
        String otpCode,
        Instant expiresAt,
        int maxAttempts
) {
}
