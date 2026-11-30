package com.campuscarry.request.entity;

/** Mirrors the Postgres {@code request_status} enum after V4 migration. */
public enum RequestStatus {
    /** Created, but the requester hasn't completed escrow checkout yet — not visible in the feed. */
    PENDING_PAYMENT,
    OPEN,
    ACCEPTED,
    PURCHASED,
    IN_TRANSIT,
    READY_FOR_HANDOVER,
    COMPLETED,
    CANCELLED,
    DISPUTED,
    EXPIRED;

    /** Statuses a requester, assigned helper, or admin is still allowed to cancel from. */
    public boolean isCancellable() {
        return this == PENDING_PAYMENT || this == OPEN || this == ACCEPTED
                || this == PURCHASED || this == IN_TRANSIT;
    }
}
