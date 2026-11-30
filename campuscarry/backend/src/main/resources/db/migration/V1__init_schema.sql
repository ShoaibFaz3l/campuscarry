-- ============================================================================
-- CampusCarry — V1__init_schema.sql
-- Full baseline schema: auth/profiles, marketplace, escrow, purchase/handover,
-- chat, trust/ratings, disputes, audit.
-- Target: PostgreSQL 16
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;   -- gen_random_uuid()
CREATE EXTENSION IF NOT EXISTS citext;     -- case-insensitive email

-- ----------------------------------------------------------------------------
-- Reusable trigger: keep updated_at fresh
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ----------------------------------------------------------------------------
-- Enum types
-- ----------------------------------------------------------------------------
CREATE TYPE verification_status AS ENUM ('PENDING', 'APPROVED', 'REJECTED');

CREATE TYPE request_status AS ENUM (
    'DRAFT',              -- created, awaiting payment
    'PENDING_PAYMENT',    -- escrow payment initiated
    'ACTIVE',             -- funded, visible on feed, awaiting acceptance
    'ASSIGNED',            -- accepted by a helper
    'IN_PROGRESS',          -- helper purchasing / en route
    'DELIVERED',            -- handover OTP verified
    'COMPLETED',             -- reward released, ratings allowed
    'CANCELLED',
    'DISPUTED',
    'REFUNDED'
);

CREATE TYPE task_assignment_status AS ENUM (
    'ACCEPTED',
    'PURCHASING',
    'PURCHASED',
    'EN_ROUTE',
    'AWAITING_HANDOVER',
    'HANDED_OVER',
    'COMPLETED',
    'CANCELLED',
    'DISPUTED'
);

CREATE TYPE payment_status AS ENUM (
    'INITIATED',
    'AUTHORIZED',
    'CAPTURED',
    'FAILED',
    'REFUNDED',
    'PARTIALLY_REFUNDED'
);

CREATE TYPE payment_event_type AS ENUM (
    'INITIATED', 'AUTHORIZED', 'CAPTURED', 'FAILED', 'REFUND_INITIATED',
    'REFUND_COMPLETED', 'WEBHOOK_RECEIVED', 'CHARGEBACK'
);

CREATE TYPE settlement_status AS ENUM ('PENDING', 'RELEASED', 'HELD', 'REVERSED', 'FAILED');

CREATE TYPE refund_status AS ENUM ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED');

CREATE TYPE otp_status AS ENUM ('ACTIVE', 'VERIFIED', 'EXPIRED', 'INVALIDATED');

CREATE TYPE chat_message_type AS ENUM ('TEXT', 'IMAGE', 'SYSTEM', 'RECEIPT_SHARE', 'LOCATION');

CREATE TYPE dispute_status AS ENUM ('OPEN', 'UNDER_REVIEW', 'RESOLVED', 'CLOSED');

CREATE TYPE dispute_resolution AS ENUM (
    'FAVOR_REQUESTER', 'FAVOR_HELPER', 'PARTIAL_REFUND', 'NO_ACTION', 'ESCALATED'
);

-- ============================================================================
-- PHASE 1: Auth & Profiles
-- ============================================================================

CREATE TABLE users (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email               CITEXT NOT NULL UNIQUE,
    phone               VARCHAR(20) UNIQUE,
    password_hash       VARCHAR(255) NOT NULL,
    full_name           VARCHAR(150) NOT NULL,
    campus_id           VARCHAR(100),
    student_id_number   VARCHAR(50),
    avatar_url          TEXT,
    is_email_verified   BOOLEAN NOT NULL DEFAULT FALSE,
    is_phone_verified   BOOLEAN NOT NULL DEFAULT FALSE,
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    is_locked           BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at        TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_users_campus_id ON users (campus_id);
CREATE TRIGGER trg_users_updated_at BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE roles (
    id          SERIAL PRIMARY KEY,
    name        VARCHAR(30) NOT NULL UNIQUE,          -- STUDENT, HELPER, ADMIN, MODERATOR
    description VARCHAR(255)
);

CREATE TABLE user_roles (
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role_id     INTEGER NOT NULL REFERENCES roles (id) ON DELETE RESTRICT,
    granted_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE student_verifications (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                 UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    campus_name             VARCHAR(150) NOT NULL,
    student_id_document_url TEXT NOT NULL,
    verification_status     verification_status NOT NULL DEFAULT 'PENDING',
    verified_by             UUID REFERENCES users (id),
    verified_at             TIMESTAMPTZ,
    rejection_reason        VARCHAR(500),
    submitted_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_student_verifications_user ON student_verifications (user_id);
CREATE INDEX idx_student_verifications_status ON student_verifications (verification_status);
CREATE TRIGGER trg_student_verifications_updated_at BEFORE UPDATE ON student_verifications
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE refresh_tokens (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash      VARCHAR(255) NOT NULL UNIQUE,
    issued_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at      TIMESTAMPTZ NOT NULL,
    revoked_at      TIMESTAMPTZ,
    replaced_by_id  UUID REFERENCES refresh_tokens (id)
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);

-- ============================================================================
-- PHASE 2: Marketplace (Requests & Categories)
-- ============================================================================

CREATE TABLE request_categories (
    id          SERIAL PRIMARY KEY,
    name        VARCHAR(80) NOT NULL UNIQUE,
    slug        VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255),
    is_active   BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE requests (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    requester_id         UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    category_id          INTEGER NOT NULL REFERENCES request_categories (id),
    title                VARCHAR(150) NOT NULL,
    description          TEXT NOT NULL,
    item_budget_amount   NUMERIC(10, 2) NOT NULL CHECK (item_budget_amount > 0),
    service_fee_amount   NUMERIC(10, 2) NOT NULL DEFAULT 0 CHECK (service_fee_amount >= 0),
    currency             VARCHAR(3) NOT NULL DEFAULT 'INR',
    delivery_location    VARCHAR(255) NOT NULL,
    campus_building      VARCHAR(150),
    needed_by            TIMESTAMPTZ,
    status               request_status NOT NULL DEFAULT 'DRAFT',
    escrow_payment_id    UUID,                       -- FK added after payments table exists
    cancellation_reason  VARCHAR(500),
    version              INTEGER NOT NULL DEFAULT 0,  -- optimistic locking
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_requests_requester ON requests (requester_id);
CREATE INDEX idx_requests_status ON requests (status);
CREATE INDEX idx_requests_category ON requests (category_id);
-- Fast feed query: active, fundable requests ordered by recency
CREATE INDEX idx_requests_active_feed ON requests (created_at DESC) WHERE status = 'ACTIVE';
CREATE TRIGGER trg_requests_updated_at BEFORE UPDATE ON requests
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ============================================================================
-- PHASE 4 (payments precede task_assignments so escrow_payment_id FK resolves)
-- Payments, Payment Events, Settlements, Refunds
-- ============================================================================

CREATE TABLE payments (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id           UUID NOT NULL REFERENCES requests (id) ON DELETE RESTRICT,
    payer_id             UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    amount               NUMERIC(10, 2) NOT NULL CHECK (amount > 0),
    currency             VARCHAR(3) NOT NULL DEFAULT 'INR',
    status               payment_status NOT NULL DEFAULT 'INITIATED',
    provider             VARCHAR(40) NOT NULL DEFAULT 'RAZORPAY',
    provider_reference   VARCHAR(150),
    idempotency_key      VARCHAR(150) NOT NULL UNIQUE,
    failure_reason       VARCHAR(500),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_payments_request ON payments (request_id);
CREATE INDEX idx_payments_payer ON payments (payer_id);
CREATE INDEX idx_payments_status ON payments (status);
CREATE TRIGGER trg_payments_updated_at BEFORE UPDATE ON payments
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

ALTER TABLE requests
    ADD CONSTRAINT fk_requests_escrow_payment
    FOREIGN KEY (escrow_payment_id) REFERENCES payments (id) ON DELETE SET NULL;

CREATE TABLE payment_events (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id          UUID NOT NULL REFERENCES payments (id) ON DELETE CASCADE,
    event_type          payment_event_type NOT NULL,
    payload             JSONB NOT NULL DEFAULT '{}'::JSONB,
    provider_event_id   VARCHAR(150),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_payment_events_payment ON payment_events (payment_id);
CREATE UNIQUE INDEX uq_payment_events_provider_event
    ON payment_events (provider_event_id) WHERE provider_event_id IS NOT NULL;

-- ============================================================================
-- PHASE 3: Staged Escrow (Task Assignments & Status History)
-- ============================================================================

CREATE TABLE task_assignments (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id             UUID NOT NULL REFERENCES requests (id) ON DELETE RESTRICT,
    helper_id              UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    status                 task_assignment_status NOT NULL DEFAULT 'ACCEPTED',
    item_budget_amount     NUMERIC(10, 2) NOT NULL CHECK (item_budget_amount > 0),
    accepted_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    expected_handover_at   TIMESTAMPTZ,
    actual_handover_at     TIMESTAMPTZ,
    cancellation_reason    VARCHAR(500),
    version                INTEGER NOT NULL DEFAULT 0,   -- optimistic locking for @Version
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Concurrency-safety guarantee: at most one *live* (non-terminal) assignment
-- per request. First writer to insert under this partial unique index wins;
-- concurrent "accept" attempts on the same request will conflict at the DB
-- level regardless of application-layer locking.
CREATE UNIQUE INDEX uq_task_assignments_one_live_per_request
    ON task_assignments (request_id)
    WHERE status NOT IN ('CANCELLED', 'COMPLETED', 'DISPUTED');

CREATE INDEX idx_task_assignments_request ON task_assignments (request_id);
CREATE INDEX idx_task_assignments_helper ON task_assignments (helper_id);
CREATE INDEX idx_task_assignments_status ON task_assignments (status);
CREATE TRIGGER trg_task_assignments_updated_at BEFORE UPDATE ON task_assignments
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE task_status_history (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_assignment_id  UUID NOT NULL REFERENCES task_assignments (id) ON DELETE CASCADE,
    from_status         task_assignment_status,
    to_status           task_assignment_status NOT NULL,
    changed_by          UUID REFERENCES users (id),
    note                VARCHAR(500),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_task_status_history_assignment ON task_status_history (task_assignment_id);

CREATE TABLE settlements (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_assignment_id     UUID NOT NULL REFERENCES task_assignments (id) ON DELETE RESTRICT,
    payment_id              UUID NOT NULL REFERENCES payments (id) ON DELETE RESTRICT,
    helper_id               UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    reimbursed_amount       NUMERIC(10, 2) NOT NULL CHECK (reimbursed_amount >= 0),
    reward_amount           NUMERIC(10, 2) NOT NULL DEFAULT 0 CHECK (reward_amount >= 0),
    platform_fee_amount     NUMERIC(10, 2) NOT NULL DEFAULT 0 CHECK (platform_fee_amount >= 0),
    status                  settlement_status NOT NULL DEFAULT 'PENDING',
    released_at             TIMESTAMPTZ,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_settlements_task_assignment ON settlements (task_assignment_id);
CREATE INDEX idx_settlements_helper ON settlements (helper_id);
CREATE INDEX idx_settlements_status ON settlements (status);
CREATE TRIGGER trg_settlements_updated_at BEFORE UPDATE ON settlements
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE refunds (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id      UUID NOT NULL REFERENCES payments (id) ON DELETE RESTRICT,
    requester_id    UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    amount          NUMERIC(10, 2) NOT NULL CHECK (amount > 0),
    reason          VARCHAR(500) NOT NULL,
    status          refund_status NOT NULL DEFAULT 'PENDING',
    provider_reference VARCHAR(150),
    processed_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_refunds_payment ON refunds (payment_id);
CREATE INDEX idx_refunds_requester ON refunds (requester_id);
CREATE TRIGGER trg_refunds_updated_at BEFORE UPDATE ON refunds
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ============================================================================
-- PHASE 4: Purchase, OTP & Chat
-- ============================================================================

CREATE TABLE purchase_receipts (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_assignment_id      UUID NOT NULL REFERENCES task_assignments (id) ON DELETE CASCADE,
    helper_id               UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    receipt_image_url       TEXT NOT NULL,
    purchase_amount         NUMERIC(10, 2) NOT NULL CHECK (purchase_amount > 0),
    store_name               VARCHAR(150),
    purchased_at             TIMESTAMPTZ NOT NULL,
    ocr_extracted_amount     NUMERIC(10, 2),
    is_verified               BOOLEAN NOT NULL DEFAULT FALSE,
    verified_by                UUID REFERENCES users (id),
    verified_at                 TIMESTAMPTZ,
    rejection_reason           VARCHAR(500),
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_purchase_receipts_assignment ON purchase_receipts (task_assignment_id);
CREATE INDEX idx_purchase_receipts_helper ON purchase_receipts (helper_id);

CREATE TABLE handover_otps (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_assignment_id  UUID NOT NULL REFERENCES task_assignments (id) ON DELETE CASCADE,
    otp_code_hash       VARCHAR(255) NOT NULL,
    status              otp_status NOT NULL DEFAULT 'ACTIVE',
    attempts            SMALLINT NOT NULL DEFAULT 0,
    max_attempts        SMALLINT NOT NULL DEFAULT 5,
    expires_at          TIMESTAMPTZ NOT NULL,
    verified_at         TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Only one ACTIVE otp per assignment at a time
CREATE UNIQUE INDEX uq_handover_otps_one_active_per_assignment
    ON handover_otps (task_assignment_id) WHERE status = 'ACTIVE';
CREATE INDEX idx_handover_otps_assignment ON handover_otps (task_assignment_id);

CREATE TABLE chat_conversations (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id          UUID NOT NULL REFERENCES requests (id) ON DELETE CASCADE,
    task_assignment_id  UUID REFERENCES task_assignments (id) ON DELETE SET NULL,
    requester_id        UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    helper_id           UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_chat_conversations_assignment ON chat_conversations (task_assignment_id)
    WHERE task_assignment_id IS NOT NULL;
CREATE INDEX idx_chat_conversations_requester ON chat_conversations (requester_id);
CREATE INDEX idx_chat_conversations_helper ON chat_conversations (helper_id);

CREATE TABLE chat_messages (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id     UUID NOT NULL REFERENCES chat_conversations (id) ON DELETE CASCADE,
    sender_id           UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    message_type        chat_message_type NOT NULL DEFAULT 'TEXT',
    content              TEXT,
    attachment_url        TEXT,
    is_read                BOOLEAN NOT NULL DEFAULT FALSE,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_chat_messages_conversation_created
    ON chat_messages (conversation_id, created_at);

-- ============================================================================
-- PHASE 5: Trust, Disputes
-- ============================================================================

CREATE TABLE ratings (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_assignment_id  UUID NOT NULL REFERENCES task_assignments (id) ON DELETE CASCADE,
    rater_id            UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    ratee_id            UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    rating_value        SMALLINT NOT NULL CHECK (rating_value BETWEEN 1 AND 5),
    comment             VARCHAR(1000),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_ratings_assignment_rater UNIQUE (task_assignment_id, rater_id)
);

CREATE INDEX idx_ratings_ratee ON ratings (ratee_id);

CREATE TABLE trust_scores (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                     UUID NOT NULL UNIQUE REFERENCES users (id) ON DELETE CASCADE,
    score                       NUMERIC(5, 2) NOT NULL DEFAULT 50.00,
    total_tasks_completed        INTEGER NOT NULL DEFAULT 0,
    total_tasks_cancelled        INTEGER NOT NULL DEFAULT 0,
    total_disputes_lost          INTEGER NOT NULL DEFAULT 0,
    average_rating                NUMERIC(3, 2),
    last_updated_at                TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at                      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE disputes (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_assignment_id  UUID NOT NULL REFERENCES task_assignments (id) ON DELETE RESTRICT,
    raised_by           UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    against_user_id      UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    reason               VARCHAR(150) NOT NULL,
    description           TEXT NOT NULL,
    status                dispute_status NOT NULL DEFAULT 'OPEN',
    resolution             dispute_resolution,
    resolution_notes        VARCHAR(1000),
    resolved_by              UUID REFERENCES users (id),
    resolved_at               TIMESTAMPTZ,
    created_at                 TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at                  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_disputes_assignment ON disputes (task_assignment_id);
CREATE INDEX idx_disputes_status ON disputes (status);
CREATE TRIGGER trg_disputes_updated_at BEFORE UPDATE ON disputes
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TABLE dispute_evidence (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dispute_id       UUID NOT NULL REFERENCES disputes (id) ON DELETE CASCADE,
    uploaded_by       UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    evidence_url       TEXT NOT NULL,
    description          VARCHAR(500),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_dispute_evidence_dispute ON dispute_evidence (dispute_id);

-- ============================================================================
-- Cross-cutting: Audit Logs
-- ============================================================================

CREATE TABLE audit_logs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id         UUID REFERENCES users (id) ON DELETE SET NULL,
    action            VARCHAR(100) NOT NULL,
    entity_type        VARCHAR(60) NOT NULL,
    entity_id            UUID,
    metadata               JSONB NOT NULL DEFAULT '{}'::JSONB,
    ip_address              INET,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_type, entity_id);
CREATE INDEX idx_audit_logs_actor ON audit_logs (actor_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at);

-- ============================================================================
-- Seed lookups (roles & categories) — safe/idempotent baseline data
-- ============================================================================

INSERT INTO roles (name, description) VALUES
    ('STUDENT', 'Can create requests as a requester'),
    ('HELPER', 'Can accept and fulfil requests'),
    ('ADMIN', 'Platform administrator'),
    ('MODERATOR', 'Handles disputes and verification review')
ON CONFLICT (name) DO NOTHING;

INSERT INTO request_categories (name, slug, description) VALUES
    ('Groceries', 'groceries', 'Everyday grocery and pantry items'),
    ('Stationery', 'stationery', 'Books, printouts, office/school supplies'),
    ('Electronics Accessories', 'electronics-accessories', 'Cables, chargers, small gadgets'),
    ('Pharmacy', 'pharmacy', 'Over-the-counter medicine and health items'),
    ('Food Delivery', 'food-delivery', 'Restaurant or bakery pickups'),
    ('Documents & Printing', 'documents-printing', 'Printing, scanning, courier drop-offs'),
    ('Personal Care', 'personal-care', 'Toiletries and personal care items'),
    ('Other', 'other', 'Anything that does not fit another category')
ON CONFLICT (slug) DO NOTHING;
