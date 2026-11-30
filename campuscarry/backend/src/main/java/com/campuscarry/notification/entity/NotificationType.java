package com.campuscarry.notification.entity;

/** Mirrors the Postgres {@code notification_type} enum from V5. */
public enum NotificationType {
    PAYMENT_ESCROWED,
    RECEIPT_UPLOADED,
    OTP_GENERATED,
    PAYOUT_RELEASED,
    GENERAL
}
