package com.campuscarry.payment.entity;

/** Mirrors the Postgres {@code escrow_status} enum introduced in V4. */
public enum EscrowStatus {
    /** Order created with the sandbox/gateway; awaiting payment confirmation. */
    INITIATED,
    /** Payment captured; funds held by CampusCarry. */
    HELD_IN_ESCROW,
    /** Handover confirmed; funds paid out to the helper's wallet. */
    RELEASED_TO_HELPER,
    /** Cancelled, expired, or disputed in the requester's favor; funds returned. */
    REFUNDED_TO_REQUESTER,
    /** Held pending manual dispute resolution. */
    DISPUTED,
    /** Payment attempt failed; requester may retry checkout. */
    FAILED,
    /** A dispute was resolved as SPLIT — part to the helper, part refunded to the requester. */
    SPLIT_SETTLED
}
