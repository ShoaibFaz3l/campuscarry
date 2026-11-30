package com.campuscarry.request.exception;

import com.campuscarry.common.exception.ApiException;
import org.springframework.http.HttpStatus;

/** Thrown when a helper's trust score is below the threshold required for a high-value request. */
public class InsufficientTrustScoreException extends ApiException {

    public InsufficientTrustScoreException(java.math.BigDecimal required, java.math.BigDecimal actual) {
        super(HttpStatus.FORBIDDEN, "INSUFFICIENT_TRUST_SCORE",
                "This request's budget exceeds \u20B91000, which requires a trust score of at least "
                        + required + ". Your current score is " + actual + ".");
    }
}
