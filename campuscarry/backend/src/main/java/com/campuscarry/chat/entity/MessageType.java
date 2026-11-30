package com.campuscarry.chat.entity;

/** Mirrors the Postgres {@code chat_message_type} enum from V1. */
public enum MessageType {
    TEXT,
    IMAGE,
    SYSTEM,
    RECEIPT_SHARE,
    LOCATION
}
