package com.campuscarry.handover.exception;

import com.campuscarry.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class OtpAttemptsExceededException extends ApiException {
    public OtpAttemptsExceededException() {
        super(HttpStatus.LOCKED, "OTP_ATTEMPTS_EXCEEDED",
                "Too many incorrect attempts. Ask the requester to generate a new OTP.");
    }
}
