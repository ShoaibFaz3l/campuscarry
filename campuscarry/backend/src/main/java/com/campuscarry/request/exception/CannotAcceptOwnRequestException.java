package com.campuscarry.request.exception;

import com.campuscarry.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class CannotAcceptOwnRequestException extends ApiException {

    public CannotAcceptOwnRequestException() {
        super(HttpStatus.BAD_REQUEST, "CANNOT_ACCEPT_OWN_REQUEST", "You cannot accept your own request.");
    }
}
