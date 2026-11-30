-- ============================================================================
-- CampusCarry — V8__add_helper_payout_and_upi.sql
--
-- Adds UPI ID and banking payout fields to users, and payout tracking fields
-- to payment_transactions for real UPI payouts via RazorpayX.
-- ============================================================================

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS upi_id VARCHAR(100),
    ADD COLUMN IF NOT EXISTS bank_account_number VARCHAR(50),
    ADD COLUMN IF NOT EXISTS bank_ifsc VARCHAR(20),
    ADD COLUMN IF NOT EXISTS account_holder_name VARCHAR(150),
    ADD COLUMN IF NOT EXISTS auto_payout_enabled BOOLEAN NOT NULL DEFAULT true;

ALTER TABLE payment_transactions
    ADD COLUMN IF NOT EXISTS payout_id VARCHAR(150),
    ADD COLUMN IF NOT EXISTS payout_status VARCHAR(50) DEFAULT 'NONE',
    ADD COLUMN IF NOT EXISTS payout_upi_id VARCHAR(100),
    ADD COLUMN IF NOT EXISTS payout_at TIMESTAMP WITH TIME ZONE;

CREATE TABLE IF NOT EXISTS wallet_withdrawals (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    amount NUMERIC(10, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    payout_id VARCHAR(150),
    payout_mode VARCHAR(20) NOT NULL DEFAULT 'UPI',
    target_upi_id VARCHAR(100),
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    failure_reason VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    processed_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX IF NOT EXISTS idx_wallet_withdrawals_user ON wallet_withdrawals(user_id);
CREATE INDEX IF NOT EXISTS idx_wallet_withdrawals_status ON wallet_withdrawals(status);
