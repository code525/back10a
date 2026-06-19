-- =============================================
-- V10__recreate_quotations_table.sql
-- Drop old line-item Quotation model and recreate
-- as a unified quotation referencing either
-- an Inquiry OR an Rfq (never both, never neither)
-- =============================================

DROP TABLE IF EXISTS quotation_items CASCADE;
DROP TABLE IF EXISTS quotations CASCADE;

CREATE TABLE quotations
(
    id                  UUID                        NOT NULL DEFAULT gen_random_uuid(),
    reference_number    VARCHAR(50)                 NOT NULL,
    inquiry_id          UUID,
    rfq_id              UUID,
    supplier_id         UUID                        NOT NULL,
    status              VARCHAR(20)                 NOT NULL DEFAULT 'DRAFT',
    price               NUMERIC(19, 2)              NOT NULL,
    currency            VARCHAR(10)                 NOT NULL DEFAULT 'USD',
    available_quantity  NUMERIC(19, 4)              NOT NULL,
    delivery_time_days  INTEGER,
    validity_days       INTEGER                     NOT NULL,
    payment_conditions  VARCHAR(500),
    notes               TEXT,
    rejection_reason    TEXT,
    submitted_at        TIMESTAMP WITHOUT TIME ZONE,
    reviewed_at         TIMESTAMP WITHOUT TIME ZONE,
    reviewed_by_id      UUID,
    created_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_quotations             PRIMARY KEY (id),
    CONSTRAINT uk_quotations_reference   UNIQUE (reference_number),
    CONSTRAINT uk_quotations_inquiry_supplier UNIQUE (inquiry_id, supplier_id),
    CONSTRAINT uk_quotations_rfq_supplier     UNIQUE (rfq_id, supplier_id),
    CONSTRAINT fk_quotations_inquiry     FOREIGN KEY (inquiry_id)     REFERENCES inquiries (id) ON DELETE CASCADE,
    CONSTRAINT fk_quotations_rfq         FOREIGN KEY (rfq_id)         REFERENCES rfqs      (id) ON DELETE CASCADE,
    CONSTRAINT fk_quotations_supplier    FOREIGN KEY (supplier_id)    REFERENCES users     (id) ON DELETE RESTRICT,
    CONSTRAINT fk_quotations_reviewed_by FOREIGN KEY (reviewed_by_id) REFERENCES users     (id) ON DELETE SET NULL,
    CONSTRAINT chk_quotations_status     CHECK (status IN ('DRAFT','SUBMITTED','UNDER_REVIEW','ACCEPTED','REJECTED','WITHDRAWN')),
    CONSTRAINT chk_quotations_price      CHECK (price >= 0),
    CONSTRAINT chk_quotations_quantity   CHECK (available_quantity > 0),
    CONSTRAINT chk_quotations_validity   CHECK (validity_days > 0),
    CONSTRAINT chk_quotations_delivery   CHECK (delivery_time_days IS NULL OR delivery_time_days > 0),

    -- Exactly one of inquiry_id / rfq_id must be set
    CONSTRAINT chk_quotations_exactly_one_parent CHECK (
        (inquiry_id IS NOT NULL AND rfq_id IS NULL) OR
        (inquiry_id IS NULL AND rfq_id IS NOT NULL)
        )
);

CREATE INDEX IF NOT EXISTS idx_quotations_inquiry_id  ON quotations (inquiry_id);
CREATE INDEX IF NOT EXISTS idx_quotations_rfq_id      ON quotations (rfq_id);
CREATE INDEX IF NOT EXISTS idx_quotations_supplier_id ON quotations (supplier_id);
CREATE INDEX IF NOT EXISTS idx_quotations_status      ON quotations (status);
CREATE INDEX IF NOT EXISTS idx_quotations_created_at  ON quotations (created_at DESC);