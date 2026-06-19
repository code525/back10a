-- =============================================
-- V6__create_admin_validations_table.sql
-- Admin Validation table
-- =============================================

CREATE TABLE IF NOT EXISTS admin_validations
(
    id                     UUID                        NOT NULL DEFAULT gen_random_uuid(),
    type                   VARCHAR(30)                 NOT NULL,
    status                 VARCHAR(30)                 NOT NULL DEFAULT 'PENDING',
    target_id              UUID                        NOT NULL,
    target_reference       VARCHAR(255)                NOT NULL,
    requester_id           UUID                        NOT NULL,
    validator_id           UUID,
    subject                VARCHAR(255)                NOT NULL,
    description            TEXT,
    admin_notes            TEXT,
    revision_instructions  TEXT,
    validated_at           TIMESTAMP WITHOUT TIME ZONE,
    due_date               TIMESTAMP WITHOUT TIME ZONE,
    created_at             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_admin_validations          PRIMARY KEY (id),
    CONSTRAINT fk_admin_validations_requester FOREIGN KEY (requester_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_admin_validations_validator FOREIGN KEY (validator_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_admin_validations_type    CHECK (type   IN ('RFQ_REVIEW','QUOTATION_REVIEW','SUPPLIER_ONBOARDING','DISPUTE_RESOLUTION')),
    CONSTRAINT chk_admin_validations_status  CHECK (status IN ('PENDING','APPROVED','REJECTED','REVISION_REQUESTED'))
    );

CREATE INDEX IF NOT EXISTS idx_admin_validations_status       ON admin_validations (status);
CREATE INDEX IF NOT EXISTS idx_admin_validations_type         ON admin_validations (type);
CREATE INDEX IF NOT EXISTS idx_admin_validations_target_id    ON admin_validations (target_id);
CREATE INDEX IF NOT EXISTS idx_admin_validations_requester_id ON admin_validations (requester_id);
CREATE INDEX IF NOT EXISTS idx_admin_validations_validator_id ON admin_validations (validator_id);
CREATE INDEX IF NOT EXISTS idx_admin_validations_created_at   ON admin_validations (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_admin_validations_due_date     ON admin_validations (due_date);