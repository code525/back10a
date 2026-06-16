-- =============================================
-- V2__create_rfq_tables.sql
-- RFQ and RFQ Items tables
-- =============================================

CREATE TABLE IF NOT EXISTS rfqs
(
    id                   UUID                        NOT NULL DEFAULT gen_random_uuid(),
    reference_number     VARCHAR(50)                 NOT NULL,
    title                VARCHAR(255)                NOT NULL,
    description          TEXT,
    status               VARCHAR(30)                 NOT NULL DEFAULT 'DRAFT',
    priority             VARCHAR(20)                 NOT NULL DEFAULT 'MEDIUM',
    buyer_id             UUID                        NOT NULL,
    submission_deadline  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    budget               NUMERIC(19, 2),
    currency             VARCHAR(10)                          DEFAULT 'USD',
    delivery_location    VARCHAR(255),
    terms_and_conditions TEXT,
    published_at         TIMESTAMP WITHOUT TIME ZONE,
    closed_at            TIMESTAMP WITHOUT TIME ZONE,
    created_at           TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_rfqs PRIMARY KEY (id),
    CONSTRAINT uk_rfqs_reference_number UNIQUE (reference_number),
    CONSTRAINT fk_rfqs_buyer FOREIGN KEY (buyer_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_rfqs_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'UNDER_REVIEW', 'AWARDED', 'CLOSED', 'CANCELLED')),
    CONSTRAINT chk_rfqs_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    CONSTRAINT chk_rfqs_budget CHECK (budget IS NULL OR budget >= 0)
    );

CREATE INDEX IF NOT EXISTS idx_rfqs_buyer_id ON rfqs (buyer_id);
CREATE INDEX IF NOT EXISTS idx_rfqs_status ON rfqs (status);
CREATE INDEX IF NOT EXISTS idx_rfqs_priority ON rfqs (priority);
CREATE INDEX IF NOT EXISTS idx_rfqs_submission_deadline ON rfqs (submission_deadline);
CREATE INDEX IF NOT EXISTS idx_rfqs_created_at ON rfqs (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_rfqs_reference_number ON rfqs (reference_number);

-- -----------------------------------------------

CREATE TABLE IF NOT EXISTS rfq_items
(
    id                   UUID                        NOT NULL DEFAULT gen_random_uuid(),
    rfq_id               UUID                        NOT NULL,
    item_number          INTEGER                     NOT NULL,
    description          TEXT                        NOT NULL,
    quantity             NUMERIC(19, 4)              NOT NULL,
    unit_of_measure      VARCHAR(50)                 NOT NULL,
    estimated_unit_price NUMERIC(19, 2),
    notes                TEXT,
    created_at           TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_rfq_items PRIMARY KEY (id),
    CONSTRAINT fk_rfq_items_rfq FOREIGN KEY (rfq_id) REFERENCES rfqs (id) ON DELETE CASCADE,
    CONSTRAINT chk_rfq_items_quantity CHECK (quantity > 0),
    CONSTRAINT chk_rfq_items_price CHECK (estimated_unit_price IS NULL OR estimated_unit_price >= 0),
    CONSTRAINT uk_rfq_items_rfq_item_number UNIQUE (rfq_id, item_number)
    );

CREATE INDEX IF NOT EXISTS idx_rfq_items_rfq_id ON rfq_items (rfq_id);