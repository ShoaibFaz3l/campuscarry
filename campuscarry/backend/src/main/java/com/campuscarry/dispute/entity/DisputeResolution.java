package com.campuscarry.dispute.entity;

/** Mirrors the Postgres {@code dispute_resolution} enum after V6 (narrowed to the three admin actions). */
public enum DisputeResolution {
    REFUND_REQUESTER,
    PAY_HELPER,
    SPLIT
}
