-- =============================================
-- V13__create_rfq_targeted_suppliers.sql
-- Join table for admin-targeted supplier publishing
-- =============================================

CREATE TABLE IF NOT EXISTS rfq_targeted_suppliers (
                                                      rfq_id      UUID NOT NULL,
                                                      supplier_id UUID NOT NULL,

                                                      CONSTRAINT pk_rfq_targeted_suppliers PRIMARY KEY (rfq_id, supplier_id),
    CONSTRAINT fk_rfq_targeted_suppliers_rfq
    FOREIGN KEY (rfq_id) REFERENCES rfqs (id) ON DELETE CASCADE,
    CONSTRAINT fk_rfq_targeted_suppliers_supplier
    FOREIGN KEY (supplier_id) REFERENCES users (id) ON DELETE CASCADE
    );

CREATE INDEX IF NOT EXISTS idx_rfq_targeted_suppliers_rfq_id ON rfq_targeted_suppliers (rfq_id);
CREATE INDEX IF NOT EXISTS idx_rfq_targeted_suppliers_supplier_id ON rfq_targeted_suppliers (supplier_id);