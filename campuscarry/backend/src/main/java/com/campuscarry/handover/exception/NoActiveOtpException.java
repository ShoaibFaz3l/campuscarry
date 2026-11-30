package com.campuscarry.handover.exception;

import com.campuscarry.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class NoActiveOtpException extends ApiException {
    public NoActiveOtpException() {
        super(HttpStatus.CONFLICT, "NO_ACTIVE_OTP",
                "No active handover OTP exists for this task. Ask the requester to generate one.");
    }
}
