package com.campuscarry.handover.entity;

/** Mirrors the Postgres {@code otp_status} enum from V1. */
public enum OtpStatus {
    ACTIVE,
    VERIFIED,
    EXPIRED,
    INVALIDATED
}
