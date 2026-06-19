-- =============================================
-- V7__create_products_table.sql
-- Products table — supplier catalog
-- =============================================

CREATE TABLE IF NOT EXISTS products
(
    id               UUID                        NOT NULL DEFAULT gen_random_uuid(),
    name             VARCHAR(255)                NOT NULL,
    description      TEXT,
    category         VARCHAR(100)                NOT NULL,
    sub_category     VARCHAR(100),
    unit_of_measure  VARCHAR(50)                 NOT NULL,
    origin_country   VARCHAR(100),
    brand            VARCHAR(100),
    reference_code   VARCHAR(100),
    specifications   TEXT,
    status           VARCHAR(30)                 NOT NULL DEFAULT 'PENDING_VALIDATION',
    supplier_id      UUID                        NOT NULL,
    validated_by_id  UUID,
    validated_at     TIMESTAMP WITHOUT TIME ZONE,
    rejection_reason TEXT,
    created_at       TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_products               PRIMARY KEY (id),
    CONSTRAINT fk_products_supplier      FOREIGN KEY (supplier_id)     REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_products_validated_by  FOREIGN KEY (validated_by_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_products_status       CHECK (status IN ('PENDING_VALIDATION','APPROVED','REJECTED','SUSPENDED'))
    );

CREATE INDEX IF NOT EXISTS idx_products_supplier_id ON products (supplier_id);
CREATE INDEX IF NOT EXISTS idx_products_status      ON products (status);
CREATE INDEX IF NOT EXISTS idx_products_category    ON products (category);
CREATE INDEX IF NOT EXISTS idx_products_created_at  ON products (created_at DESC);