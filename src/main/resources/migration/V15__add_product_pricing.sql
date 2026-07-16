ALTER TABLE products
    ADD COLUMN price_type VARCHAR(20),
    ADD COLUMN currency VARCHAR(10),
    ADD COLUMN unit_price NUMERIC(14,2),
    ADD COLUMN max_price NUMERIC(14,2),
    ADD COLUMN price_valid_until DATE;