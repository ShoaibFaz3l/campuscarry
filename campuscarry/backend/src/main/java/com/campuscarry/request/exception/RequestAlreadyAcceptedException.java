package com.campuscarry.request.exception;

import com.campuscarry.common.exception.ApiException;
import org.springframework.http.HttpStatus;

import java.util.UUID;

/**
 * Thrown when the atomic {@code UPDATE ... WHERE status = 'OPEN'} claim in
 * {@link com.campuscarry.request.repository.RequestRepository#acceptIfOpen}
 * affects zero rows — i.e. another helper won the race, the requester
 * cancelled it, or it expired between the caller loading the request and
 * attempting to accept it.
 */
public class RequestAlreadyAcceptedException extends ApiException {

    public RequestAlreadyAcceptedException(UUID requestId) {
        super(HttpStatus.CONFLICT, "REQUEST_ALREADY_ACCEPTED",
                "This request (" + requestId + ") is no longer open — someone else may have just accepted it.");
    }
}
