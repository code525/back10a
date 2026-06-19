-- =============================================
-- V9__recreate_rfqs_table.sql
-- Drop old RFQ (line-item model) and recreate
-- as buyer custom-product request with shared form
-- =============================================

DROP TABLE IF EXISTS rfq_items CASCADE;
DROP TABLE IF EXISTS rfqs CASCADE;

CREATE TABLE rfqs
(
    id                      UUID                        NOT NULL DEFAULT gen_random_uuid(),
    reference_number        VARCHAR(50)                 NOT NULL,
    buyer_id                UUID                        NOT NULL,
    status                  VARCHAR(30)                 NOT NULL DEFAULT 'DRAFT',
    priority                VARCHAR(20)                 NOT NULL DEFAULT 'MEDIUM',
    title                   VARCHAR(255)                NOT NULL,
    description             TEXT,

    -- Manually entered product (custom product, not from catalog)
    product_name            VARCHAR(255)                NOT NULL,
    product_category        VARCHAR(100),
    product_specifications  TEXT,

    -- Shared QuotationRequestForm fields (identical to inquiries table)
    quantity                NUMERIC(19, 4)              NOT NULL,
    unit_of_measure         VARCHAR(50)                 NOT NULL,
    packaging               VARCHAR(255),
    quality_grade           VARCHAR(255),
    logistics_preferences   TEXT,
    incoterms               VARCHAR(10),
    desired_delivery_date   DATE,
    destination_country     VARCHAR(100),
    destination_city        VARCHAR(100),
    shipping_method         VARCHAR(20),
    payment_option          VARCHAR(30),
    payment_terms           VARCHAR(255),
    certifications          TEXT,
    additional_requirements TEXT,
    special_conditions      TEXT,

    -- Admin validation
    validated_by_id         UUID,
    validated_at            TIMESTAMP WITHOUT TIME ZONE,
    rejection_reason        TEXT,
    admin_notes             TEXT,

    -- Lifecycle timestamps
    published_at            TIMESTAMP WITHOUT TIME ZONE,
    awarded_at              TIMESTAMP WITHOUT TIME ZONE,
    closed_at               TIMESTAMP WITHOUT TIME ZONE,
    created_at              TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_rfqs                  PRIMARY KEY (id),
    CONSTRAINT uk_rfqs_reference_number UNIQUE (reference_number),
    CONSTRAINT fk_rfqs_buyer            FOREIGN KEY (buyer_id)        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_rfqs_validated_by     FOREIGN KEY (validated_by_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_rfqs_status          CHECK (status IN (
                                                          'DRAFT','SUBMITTED','UNDER_ADMIN_REVIEW','APPROVED',
                                                          'REJECTED','PUBLISHED','AWARDED','CLOSED','CANCELLED'
        )),
    CONSTRAINT chk_rfqs_priority        CHECK (priority IN ('LOW','MEDIUM','HIGH','URGENT')),
    CONSTRAINT chk_rfqs_quantity        CHECK (quantity > 0)
);

CREATE INDEX IF NOT EXISTS idx_rfqs_buyer_id           ON rfqs (buyer_id);
CREATE INDEX IF NOT EXISTS idx_rfqs_status             ON rfqs (status);
CREATE INDEX IF NOT EXISTS idx_rfqs_priority           ON rfqs (priority);
CREATE INDEX IF NOT EXISTS idx_rfqs_created_at         ON rfqs (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_rfqs_reference_number   ON rfqs (reference_number);