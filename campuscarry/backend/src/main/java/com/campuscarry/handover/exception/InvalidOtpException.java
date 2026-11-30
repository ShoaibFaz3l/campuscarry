package com.campuscarry.handover.exception;

import com.campuscarry.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidOtpException extends ApiException {
    public InvalidOtpException(int attemptsRemaining) {
        super(HttpStatus.BAD_REQUEST, "INVALID_OTP",
                "Incorrect OTP. " + attemptsRemaining + " attempt(s) remaining.");
    }
}
