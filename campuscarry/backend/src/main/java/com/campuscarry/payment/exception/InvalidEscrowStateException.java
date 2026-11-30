package com.campuscarry.payment.exception;

import com.campuscarry.common.exception.ApiException;
import com.campuscarry.payment.entity.EscrowStatus;
import org.springframework.http.HttpStatus;

/** Thrown when an escrow action (release/refund/verify) is attempted from a status that doesn't allow it. */
public class InvalidEscrowStateException extends ApiException {

    public InvalidEscrowStateException(EscrowStatus currentStatus, String action) {
        super(HttpStatus.CONFLICT, "INVALID_ESCROW_STATE",
                "This escrow transaction cannot be " + action + " while it is " + currentStatus + ".");
    }
}
