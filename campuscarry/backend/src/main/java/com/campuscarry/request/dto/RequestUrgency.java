package com.campuscarry.request.dto;

import java.time.Duration;
import java.time.Instant;

/** Coarse deadline-proximity buckets used by the marketplace feed's urgency filter. */
public enum RequestUrgency {
    URGENT(Duration.ofHours(24)),
    SOON(Duration.ofDays(3)),
    ANYTIME(null);

    private final Duration within;

    RequestUrgency(Duration within) {
        this.within = within;
    }

    /** The cutoff instant a request's deadline must fall before to match this bucket, or null for no cutoff. */
    public Instant cutoffFrom(Instant now) {
        return within == null ? null : now.plus(within);
    }
}
