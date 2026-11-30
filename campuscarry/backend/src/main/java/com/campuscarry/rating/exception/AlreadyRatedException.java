package com.campuscarry.rating.exception;

import com.campuscarry.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class AlreadyRatedException extends ApiException {
    public AlreadyRatedException() {
        super(HttpStatus.CONFLICT, "ALREADY_RATED", "You've already submitted a rating for this task.");
    }
}
