package com.campuscarry.dispute.entity;

/** Mirrors the Postgres {@code dispute_status} enum from V1. */
public enum DisputeStatus {
    OPEN,
    UNDER_REVIEW,
    RESOLVED,
    CLOSED
}
