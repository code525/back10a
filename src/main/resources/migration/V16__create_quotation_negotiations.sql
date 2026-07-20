CREATE TABLE quotation_negotiations (
                                        id UUID PRIMARY KEY,
                                        quotation_id UUID NOT NULL,
                                        proposed_by_id UUID NOT NULL,
                                        proposed_by_role VARCHAR(20) NOT NULL,
                                        price NUMERIC(19,2) NOT NULL,
                                        currency VARCHAR(10) NOT NULL,
                                        available_quantity NUMERIC(19,4),
                                        delivery_time_days INTEGER,
                                        validity_days INTEGER,
                                        payment_conditions VARCHAR(500),
                                        message VARCHAR(2000),
                                        created_at TIMESTAMP NOT NULL,
                                        updated_at TIMESTAMP,
                                        CONSTRAINT fk_negotiation_quotation FOREIGN KEY (quotation_id) REFERENCES quotations(id) ON DELETE CASCADE,
                                        CONSTRAINT fk_negotiation_proposed_by FOREIGN KEY (proposed_by_id) REFERENCES users(id)
);

CREATE INDEX idx_negotiations_quotation_id ON quotation_negotiations(quotation_id);