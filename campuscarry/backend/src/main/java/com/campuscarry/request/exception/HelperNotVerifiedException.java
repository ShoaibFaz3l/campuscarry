package com.campuscarry.request.exception;

import com.campuscarry.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class HelperNotVerifiedException extends ApiException {

    public HelperNotVerifiedException() {
        super(HttpStatus.FORBIDDEN, "STUDENT_NOT_VERIFIED",
                "You must complete student verification before you can do this.");
    }
}
