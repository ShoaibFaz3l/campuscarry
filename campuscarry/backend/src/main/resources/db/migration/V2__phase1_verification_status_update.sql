-- ============================================================================
-- CampusCarry — V2__phase1_verification_status_update.sql
-- Phase 1 requires verification_status values: PENDING, VERIFIED, REJECTED,
-- SUSPENDED. V1 shipped with PENDING, APPROVED, REJECTED. Rename APPROVED ->
-- VERIFIED and add SUSPENDED (a verification that was approved but later
-- pulled, e.g. after a dispute finding of fraudulent documents).
--
-- NOTE: ALTER TYPE ... ADD VALUE cannot be referenced in the same
-- transaction it was added in on PostgreSQL < 12; PG16 (our target) allows
-- it, but we still keep this migration free of any DML that uses the new
-- value to stay safe across Flyway's transactional wrapping.
-- ============================================================================

ALTER TYPE verification_status RENAME VALUE 'APPROVED' TO 'VERIFIED';
ALTER TYPE verification_status ADD VALUE IF NOT EXISTS 'SUSPENDED';
