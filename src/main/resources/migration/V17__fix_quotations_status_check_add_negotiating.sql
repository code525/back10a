
ALTER TABLE quotations DROP CONSTRAINT chk_quotations_status;

ALTER TABLE quotations ADD CONSTRAINT chk_quotations_status
    CHECK (status IN ('DRAFT', 'SUBMITTED', 'NEGOTIATING', 'ACCEPTED', 'REJECTED', 'WITHDRAWN'));