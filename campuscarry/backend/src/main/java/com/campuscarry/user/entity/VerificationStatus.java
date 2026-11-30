package com.campuscarry.user.entity;

/** Mirrors the Postgres {@code verification_status} enum after V2 migration. */
public enum VerificationStatus {
    PENDING,
    VERIFIED,
    REJECTED,
    SUSPENDED
}
