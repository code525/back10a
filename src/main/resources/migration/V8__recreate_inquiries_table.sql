-- =============================================
-- V8__recreate_inquiries_table.sql
-- Drop old Inquiry (Q&A model) and recreate
-- as buyer product request with shared form
-- =============================================

DROP TABLE IF EXISTS inquiries CASCADE;

CREATE TABLE inquiries
(
    id                      UUID                        NOT NULL DEFAULT gen_random_uuid(),
    reference_number        VARCHAR(50)                 NOT NULL,
    buyer_id                UUID                        NOT NULL,
    product_id              UUID                        NOT NULL,
    status                  VARCHAR(30)                 NOT NULL DEFAULT 'DRAFT',
    title                   VARCHAR(255)                NOT NULL,
    description             TEXT,

    -- Shared QuotationRequestForm fields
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
    forwarded_at            TIMESTAMP WITHOUT TIME ZONE,
    awarded_at              TIMESTAMP WITHOUT TIME ZONE,
    closed_at               TIMESTAMP WITHOUT TIME ZONE,
    created_at              TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_inquiries                 PRIMARY KEY (id),
    CONSTRAINT uk_inquiries_reference       UNIQUE (reference_number),
    CONSTRAINT fk_inquiries_buyer           FOREIGN KEY (buyer_id)        REFERENCES users    (id) ON DELETE RESTRICT,
    CONSTRAINT fk_inquiries_product         FOREIGN KEY (product_id)      REFERENCES products (id) ON DELETE RESTRICT,
    CONSTRAINT fk_inquiries_validated_by    FOREIGN KEY (validated_by_id) REFERENCES users    (id) ON DELETE SET NULL,
    CONSTRAINT chk_inquiries_status         CHECK (status IN (
                                                              'DRAFT','SUBMITTED','UNDER_ADMIN_REVIEW','APPROVED',
                                                              'REJECTED','FORWARDED_TO_SUPPLIERS','AWARDED','CLOSED','CANCELLED'
        )),
    CONSTRAINT chk_inquiries_quantity       CHECK (quantity > 0)
);

CREATE INDEX IF NOT EXISTS idx_inquiries_buyer_id   ON inquiries (buyer_id);
CREATE INDEX IF NOT EXISTS idx_inquiries_product_id ON inquiries (product_id);
CREATE INDEX IF NOT EXISTS idx_inquiries_status     ON inquiries (status);
CREATE INDEX IF NOT EXISTS idx_inquiries_created_at ON inquiries (created_at DESC);