package com.campuscarry.dispute.exception;

import com.campuscarry.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class DisputeAlreadyOpenException extends ApiException {
    public DisputeAlreadyOpenException() {
        super(HttpStatus.CONFLICT, "DISPUTE_ALREADY_OPEN", "There is already an open dispute for this task.");
    }
}
