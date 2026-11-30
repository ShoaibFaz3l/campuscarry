-- ============================================================================
-- CampusCarry — V3__phase2_request_marketplace.sql
-- Phase 2 asks for a simpler, single-table request lifecycle: helper_id and
-- status live directly on `requests` (no join through task_assignments for
-- acceptance), with a new 9-value status enum and marketplace-specific
-- fields (brand_model, max_item_budget, helper_reward, total_amount,
-- preferred_shop, campus_handover_location, deadline).
--
-- `task_assignments` (from V1) is left untouched and unused for now — it
-- remains available for Phase 3 (Staged Escrow) to decide whether it wants
-- a richer assignment/status-history model layered on top of this simpler
-- acceptance flow, or to source directly from `requests`.
-- ============================================================================

-- --- 1. Replace the request_status enum wholesale (old values don't map
--        1:1 onto the new lifecycle, so we swap the type rather than
--        ALTER TYPE ... RENAME VALUE) ---

CREATE TYPE request_status_new AS ENUM (
    'OPEN', 'ACCEPTED', 'PURCHASED', 'IN_TRANSIT', 'READY_FOR_HANDOVER',
    'COMPLETED', 'CANCELLED', 'DISPUTED', 'EXPIRED'
);

ALTER TABLE requests ADD COLUMN status_new request_status_new;

UPDATE requests SET status_new = (CASE status::text
    WHEN 'DRAFT'           THEN 'OPEN'
    WHEN 'PENDING_PAYMENT' THEN 'OPEN'
    WHEN 'ACTIVE'          THEN 'OPEN'
    WHEN 'ASSIGNED'        THEN 'ACCEPTED'
    WHEN 'IN_PROGRESS'     THEN 'PURCHASED'
    WHEN 'DELIVERED'       THEN 'READY_FOR_HANDOVER'
    WHEN 'COMPLETED'       THEN 'COMPLETED'
    WHEN 'CANCELLED'       THEN 'CANCELLED'
    WHEN 'DISPUTED'        THEN 'DISPUTED'
    WHEN 'REFUNDED'        THEN 'CANCELLED'
    ELSE 'OPEN'
END)::request_status_new;

ALTER TABLE requests ALTER COLUMN status_new SET NOT NULL;
ALTER TABLE requests ALTER COLUMN status_new SET DEFAULT 'OPEN';

DROP INDEX IF EXISTS idx_requests_active_feed;

ALTER TABLE requests DROP COLUMN status;
ALTER TABLE requests RENAME COLUMN status_new TO status;

DROP TYPE request_status;
ALTER TYPE request_status_new RENAME TO request_status;

CREATE INDEX idx_requests_open_feed ON requests (created_at DESC) WHERE status = 'OPEN';

-- --- 2. Rename existing columns to their Phase 2 names ---

ALTER TABLE requests RENAME COLUMN item_budget_amount TO max_item_budget;
ALTER TABLE requests RENAME COLUMN needed_by TO deadline;
ALTER TABLE requests RENAME COLUMN campus_building TO campus_handover_location;

-- delivery_location is superseded by campus_handover_location; drop it.
ALTER TABLE requests DROP COLUMN delivery_location;

-- service_fee_amount is superseded by the explicit helper_reward field below.
ALTER TABLE requests DROP COLUMN service_fee_amount;

-- --- 3. Add the new marketplace fields ---

ALTER TABLE requests ADD COLUMN brand_model VARCHAR(150);
ALTER TABLE requests ADD COLUMN preferred_shop VARCHAR(150);

ALTER TABLE requests ADD COLUMN helper_reward NUMERIC(10, 2) NOT NULL DEFAULT 0
    CHECK (helper_reward >= 0);

-- Maintained by the application (max_item_budget + helper_reward) rather
-- than as a DB-generated column, so ORM code stays simple; see
-- Request.recomputeTotal() in the backend.
ALTER TABLE requests ADD COLUMN total_amount NUMERIC(10, 2) NOT NULL DEFAULT 0
    CHECK (total_amount >= 0);

ALTER TABLE requests ADD COLUMN helper_id UUID REFERENCES users (id);
ALTER TABLE requests ADD COLUMN accepted_at TIMESTAMPTZ;

CREATE INDEX idx_requests_helper ON requests (helper_id);
CREATE INDEX idx_requests_deadline ON requests (deadline);
