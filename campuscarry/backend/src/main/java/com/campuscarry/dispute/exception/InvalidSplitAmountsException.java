package com.campuscarry.dispute.exception;

import com.campuscarry.common.exception.BadRequestException;

public class InvalidSplitAmountsException extends BadRequestException {
    public InvalidSplitAmountsException(String detail) {
        super("INVALID_SPLIT_AMOUNTS", detail);
    }
}
