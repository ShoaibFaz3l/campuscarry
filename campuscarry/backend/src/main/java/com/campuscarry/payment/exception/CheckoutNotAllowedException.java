package com.campuscarry.payment.exception;

import com.campuscarry.common.exception.ApiException;
import com.campuscarry.request.entity.RequestStatus;
import org.springframework.http.HttpStatus;

/** Thrown when checkout is attempted on a request that isn't awaiting payment. */
public class CheckoutNotAllowedException extends ApiException {

    public CheckoutNotAllowedException(RequestStatus currentStatus) {
        super(HttpStatus.CONFLICT, "CHECKOUT_NOT_ALLOWED",
                "Checkout is only available while a request is awaiting payment (current status: "
                        + currentStatus + ").");
    }
}
