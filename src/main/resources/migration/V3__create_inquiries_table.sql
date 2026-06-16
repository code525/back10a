-- =============================================
-- V3__create_inquiries_table.sql
-- Inquiries table: supplier questions on RFQs
-- =============================================

CREATE TABLE IF NOT EXISTS inquiries
(
    id             UUID                        NOT NULL DEFAULT gen_random_uuid(),
    rfq_id         UUID                        NOT NULL,
    supplier_id    UUID                        NOT NULL,
    type           VARCHAR(20)                 NOT NULL DEFAULT 'GENERAL',
    status         VARCHAR(20)                 NOT NULL DEFAULT 'OPEN',
    subject        VARCHAR(255)                NOT NULL,
    question       TEXT                        NOT NULL,
    answer         TEXT,
    answered_by_id UUID,
    answered_at    TIMESTAMP WITHOUT TIME ZONE,
    is_public      BOOLEAN                     NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_inquiries         PRIMARY KEY (id),
    CONSTRAINT fk_inquiries_rfq     FOREIGN KEY (rfq_id)         REFERENCES rfqs  (id) ON DELETE CASCADE,
    CONSTRAINT fk_inquiries_supplier FOREIGN KEY (supplier_id)   REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_inquiries_answered_by FOREIGN KEY (answered_by_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_inquiries_type   CHECK (type   IN ('TECHNICAL','COMMERCIAL','DELIVERY','GENERAL')),
    CONSTRAINT chk_inquiries_status CHECK (status IN ('OPEN','ANSWERED','CLOSED'))
    );

CREATE INDEX IF NOT EXISTS idx_inquiries_rfq_id      ON inquiries (rfq_id);
CREATE INDEX IF NOT EXISTS idx_inquiries_supplier_id ON inquiries (supplier_id);
CREATE INDEX IF NOT EXISTS idx_inquiries_status      ON inquiries (status);
CREATE INDEX IF NOT EXISTS idx_inquiries_is_public   ON inquiries (is_public);
CREATE INDEX IF NOT EXISTS idx_inquiries_created_at  ON inquiries (created_at DESC);