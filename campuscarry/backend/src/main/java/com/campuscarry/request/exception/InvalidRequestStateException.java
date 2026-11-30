package com.campuscarry.request.exception;

import com.campuscarry.common.exception.ApiException;
import com.campuscarry.request.entity.RequestStatus;
import org.springframework.http.HttpStatus;

public class InvalidRequestStateException extends ApiException {

    public InvalidRequestStateException(RequestStatus currentStatus, String action) {
        super(HttpStatus.CONFLICT, "INVALID_REQUEST_STATE",
                "This request cannot be " + action + " while it is " + currentStatus + ".");
    }
}
