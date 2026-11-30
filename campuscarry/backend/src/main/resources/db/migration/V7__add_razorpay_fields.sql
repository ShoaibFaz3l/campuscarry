-- ============================================================================
-- CampusCarry — V7__add_razorpay_fields.sql
--
-- Adds Razorpay payment signature, provider identification, and indices to support
-- real Razorpay payment processing and audit tracking.
-- ============================================================================

ALTER TABLE payment_transactions
    ADD COLUMN IF NOT EXISTS gateway_signature VARCHAR(255),
    ADD COLUMN IF NOT EXISTS provider VARCHAR(50) NOT NULL DEFAULT 'RAZORPAY';

CREATE INDEX IF NOT EXISTS idx_payment_transactions_provider_order
    ON payment_transactions (provider, gateway_order_id);
