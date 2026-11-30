package com.campuscarry.handover.exception;

import com.campuscarry.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class OtpExpiredException extends ApiException {
    public OtpExpiredException() {
        super(HttpStatus.GONE, "OTP_EXPIRED",
                "This OTP has expired. Ask the requester to generate a new one.");
    }
}
