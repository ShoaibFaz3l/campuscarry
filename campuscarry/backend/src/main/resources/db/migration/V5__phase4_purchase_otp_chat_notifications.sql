-- ============================================================================
-- CampusCarry — V5__phase4_purchase_otp_chat_notifications.sql
-- Phase 4 asks for PurchaseReceipt fields actual_amount/shop_name/
-- product_photo_url; V1 shipped purchase_amount/store_name with no product
-- photo column. handover_otps already fits (otp_code_hash, status, attempts,
-- max_attempts, expires_at) — we just tighten the default max_attempts to 3
-- per spec. chat_conversations/chat_messages need no changes at all; the
-- SYSTEM message_type from V1 is exactly what auto-generated status
-- messages use. notifications is new.
-- ============================================================================

ALTER TABLE purchase_receipts RENAME COLUMN purchase_amount TO actual_amount;
ALTER TABLE purchase_receipts RENAME COLUMN store_name TO shop_name;
ALTER TABLE purchase_receipts ADD COLUMN product_photo_url TEXT;

ALTER TABLE handover_otps ALTER COLUMN max_attempts SET DEFAULT 3;

CREATE TYPE notification_type AS ENUM (
    'PAYMENT_ESCROWED',
    'RECEIPT_UPLOADED',
    'OTP_GENERATED',
    'PAYOUT_RELEASED',
    'GENERAL'
);

CREATE TABLE notifications (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type                notification_type NOT NULL DEFAULT 'GENERAL',
    title               VARCHAR(150) NOT NULL,
    message             VARCHAR(500) NOT NULL,
    related_entity_type VARCHAR(60),
    related_entity_id   UUID,
    is_read             BOOLEAN NOT NULL DEFAULT FALSE,
    read_at             TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_notifications_user_unread ON notifications (user_id, created_at DESC) WHERE is_read = FALSE;
CREATE INDEX idx_notifications_user ON notifications (user_id, created_at DESC);
