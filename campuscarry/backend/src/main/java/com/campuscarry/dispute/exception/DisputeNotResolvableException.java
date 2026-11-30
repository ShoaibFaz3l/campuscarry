package com.campuscarry.dispute.exception;

import com.campuscarry.common.exception.ApiException;
import com.campuscarry.dispute.entity.DisputeStatus;
import org.springframework.http.HttpStatus;

public class DisputeNotResolvableException extends ApiException {
    public DisputeNotResolvableException(DisputeStatus currentStatus) {
        super(HttpStatus.CONFLICT, "DISPUTE_NOT_RESOLVABLE",
                "This dispute is already " + currentStatus + " and cannot be resolved again.");
    }
}
