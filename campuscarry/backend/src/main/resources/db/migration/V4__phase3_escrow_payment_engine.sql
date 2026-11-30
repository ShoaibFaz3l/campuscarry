-- ============================================================================
-- CampusCarry — V4__phase3_escrow_payment_engine.sql
--
-- Phase 3 requires the request to be prepaid *before* it's visible as OPEN
-- ("OPEN (Prepaid in Escrow)"), so we add a PENDING_PAYMENT status that
-- precedes OPEN in the lifecycle. It also asks for TaskAssignment and
-- TaskStatusHistory to be active participants in the state machine — they
-- were left dormant after V1/Phase 2 (which tracked status directly on
-- `requests`). Rather than maintain two parallel status vocabularies
-- (task_assignment_status's ACCEPTED/PURCHASING/EN_ROUTE/... vs.
-- request_status's ACCEPTED/PURCHASED/IN_TRANSIT/...), this migration
-- retires task_assignment_status and has task_assignments/task_status_history
-- reuse request_status directly — the two tables were never populated by any
-- shipped code path, so this is a safe, non-destructive change.
--
-- Design note: Phase 0's original `payments` / `payment_events` /
-- `settlements` / `refunds` tables were speculative scaffolding for a more
-- generic payment framework and were never wired into any service. Phase 3
-- asks for a specific `PaymentTransaction` shape (item/reward/total split,
-- gateway_order_id, gateway_payment_id, a 4-state escrow_status) that doesn't
-- map cleanly onto that older shape, so this migration introduces a new
-- `payment_transactions` table as the actual source of truth going forward.
-- The old tables are left in place (unused) rather than dropped, since
-- dropping live-looking tables this deep into a schema's life is riskier
-- than just not using them.
-- ============================================================================

-- --- 1. New request lifecycle entry point: PENDING_PAYMENT precedes OPEN ---

ALTER TYPE request_status ADD VALUE IF NOT EXISTS 'PENDING_PAYMENT' BEFORE 'OPEN';

-- --- 2. Escrow status enum + payment_transactions (the new payment source of truth) ---

CREATE TYPE escrow_status AS ENUM (
    'INITIATED',            -- order created with the sandbox/gateway, awaiting payment confirmation
    'HELD_IN_ESCROW',       -- payment captured; funds held by CampusCarry
    'RELEASED_TO_HELPER',   -- handover confirmed; funds paid out to the helper's wallet
    'REFUNDED_TO_REQUESTER',-- cancelled/expired/disputed-in-requester's-favor; funds returned
    'DISPUTED',             -- held pending manual dispute resolution (Phase 5)
    'FAILED'                -- payment attempt failed; requester may retry checkout
);

CREATE TABLE payment_transactions (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id          UUID NOT NULL REFERENCES requests (id) ON DELETE RESTRICT,
    requester_id        UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    helper_id           UUID REFERENCES users (id),

    item_amount         NUMERIC(10, 2) NOT NULL CHECK (item_amount > 0),
    reward_amount       NUMERIC(10, 2) NOT NULL DEFAULT 0 CHECK (reward_amount >= 0),
    total_amount        NUMERIC(10, 2) NOT NULL CHECK (total_amount > 0),
    currency            VARCHAR(3) NOT NULL DEFAULT 'INR',

    escrow_status       escrow_status NOT NULL DEFAULT 'INITIATED',
    gateway_order_id    VARCHAR(150) NOT NULL UNIQUE,
    gateway_payment_id  VARCHAR(150),
    failure_reason      VARCHAR(500),

    held_at             TIMESTAMPTZ,
    released_at         TIMESTAMPTZ,
    refunded_at         TIMESTAMPTZ,

    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- One "live" transaction per request at a time. FAILED attempts are excluded
-- so a requester can retry checkout after a failed payment without violating
-- the constraint.
CREATE UNIQUE INDEX uq_payment_transactions_live_per_request
    ON payment_transactions (request_id)
    WHERE escrow_status <> 'FAILED';

CREATE INDEX idx_payment_transactions_status ON payment_transactions (escrow_status);
CREATE INDEX idx_payment_transactions_helper ON payment_transactions (helper_id);
CREATE INDEX idx_payment_transactions_requester ON payment_transactions (requester_id);

CREATE TRIGGER trg_payment_transactions_updated_at BEFORE UPDATE ON payment_transactions
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- --- 3. Idempotent webhook event log ---

CREATE TABLE payment_webhook_events (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    gateway_event_id    VARCHAR(150) NOT NULL UNIQUE,
    event_type          VARCHAR(60) NOT NULL,
    payload             JSONB NOT NULL DEFAULT '{}'::JSONB,
    processed_at        TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- --- 4. Helper payout wallet (mock — no real payment rail behind this yet) ---

ALTER TABLE users ADD COLUMN wallet_balance NUMERIC(10, 2) NOT NULL DEFAULT 0 CHECK (wallet_balance >= 0);

-- --- 5. Rework task_assignments/task_status_history onto request_status ---

DROP INDEX IF EXISTS uq_task_assignments_one_live_per_request;

ALTER TABLE task_assignments ADD COLUMN status_new request_status;
UPDATE task_assignments SET status_new = 'ACCEPTED';
ALTER TABLE task_assignments ALTER COLUMN status_new SET NOT NULL;
ALTER TABLE task_assignments ALTER COLUMN status_new SET DEFAULT 'ACCEPTED';
ALTER TABLE task_assignments DROP COLUMN status;
ALTER TABLE task_assignments RENAME COLUMN status_new TO status;

CREATE UNIQUE INDEX uq_task_assignments_one_live_per_request
    ON task_assignments (request_id)
    WHERE status NOT IN ('CANCELLED', 'COMPLETED', 'DISPUTED');

ALTER TABLE task_status_history DROP COLUMN from_status;
ALTER TABLE task_status_history DROP COLUMN to_status;
ALTER TABLE task_status_history ADD COLUMN from_status request_status;
ALTER TABLE task_status_history ADD COLUMN to_status request_status NOT NULL;

DROP TYPE IF EXISTS task_assignment_status;

-- --- 6. Link payment_transactions to the eventual gateway payment record on requests (already exists) ---
-- requests.escrow_payment_id (added in V1) now points at payment_transactions instead of the
-- old `payments` table's row for the same request.
ALTER TABLE requests DROP CONSTRAINT IF EXISTS fk_requests_escrow_payment;
ALTER TABLE requests
    ADD CONSTRAINT fk_requests_escrow_payment
    FOREIGN KEY (escrow_payment_id) REFERENCES payment_transactions (id) ON DELETE SET NULL;
