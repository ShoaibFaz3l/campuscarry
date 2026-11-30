-- ============================================================================
-- CampusCarry — V9__add_payment_mode_and_receipt_choice.sql
--
-- Adds payment_method ('ONLINE_ESCROW' or 'CASH_ON_HANDOVER') and
-- receipt_required (boolean) to requests.
-- ============================================================================

ALTER TABLE requests
    ADD COLUMN IF NOT EXISTS payment_method VARCHAR(50) NOT NULL DEFAULT 'ONLINE_ESCROW',
    ADD COLUMN IF NOT EXISTS receipt_required BOOLEAN NOT NULL DEFAULT true;

CREATE INDEX IF NOT EXISTS idx_requests_payment_method ON requests(payment_method);
