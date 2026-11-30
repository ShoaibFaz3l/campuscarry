package com.campuscarry.dispute.entity;

/** Mirrors the Postgres {@code dispute_reason} enum from V6. */
public enum DisputeReason {
    ITEM_NOT_RECEIVED,
    WRONG_ITEM,
    DAMAGED,
    PRICE_MISMATCH
}
