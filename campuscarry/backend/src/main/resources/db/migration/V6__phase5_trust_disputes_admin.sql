-- ============================================================================
-- CampusCarry — V6__phase5_trust_disputes_admin.sql
-- Aligns V1's ratings/disputes scaffolding with Phase 5's exact spec:
-- ratings gets renamed columns (rating_stars/feedback/task_id), disputes
-- gets a proper `reason` enum instead of free text, and the resolution
-- vocabulary narrows to the three concrete admin actions
-- (REFUND_REQUESTER/PAY_HELPER/SPLIT). escrow_status gains SPLIT_SETTLED
-- for the SPLIT resolution.
-- ============================================================================

ALTER TABLE ratings RENAME COLUMN task_assignment_id TO task_id;
ALTER TABLE ratings RENAME COLUMN ratee_id TO rated_user_id;
ALTER TABLE ratings RENAME COLUMN rating_value TO rating_stars;
ALTER TABLE ratings RENAME COLUMN comment TO feedback;

CREATE TYPE dispute_reason AS ENUM (
    'ITEM_NOT_RECEIVED',
    'WRONG_ITEM',
    'DAMAGED',
    'PRICE_MISMATCH'
);

-- `reason` was free-text VARCHAR in V1 and never populated by any shipped
-- code path, so a straight type swap (rather than a value-mapping backfill)
-- is safe here.
ALTER TABLE disputes
    ALTER COLUMN reason TYPE dispute_reason USING ('ITEM_NOT_RECEIVED'::dispute_reason);

-- Narrow dispute_resolution to the three admin actions Phase 5 asks for.
-- Also unused by any shipped code path — safe to drop the column+type and
-- recreate rather than attempt an in-place value migration.
ALTER TABLE disputes DROP COLUMN resolution;
DROP TYPE dispute_resolution;
CREATE TYPE dispute_resolution AS ENUM (
    'REFUND_REQUESTER',
    'PAY_HELPER',
    'SPLIT'
);
ALTER TABLE disputes ADD COLUMN resolution dispute_resolution;

-- Split settlements need their own escrow terminal state.
ALTER TYPE escrow_status ADD VALUE IF NOT EXISTS 'SPLIT_SETTLED';

-- Admin-visible amounts for a SPLIT resolution.
ALTER TABLE disputes ADD COLUMN split_helper_amount NUMERIC(10, 2);
ALTER TABLE disputes ADD COLUMN split_requester_amount NUMERIC(10, 2);
