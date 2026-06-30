CREATE TABLE supplier_profiles
(
    id               UUID         NOT NULL DEFAULT gen_random_uuid(),
    supplier_id      UUID         NOT NULL,
    company_name     VARCHAR(255) NOT NULL,
    description      TEXT,
    min_quantity     DOUBLE PRECISION,
    max_quantity     DOUBLE PRECISION,
    unit_of_measure  VARCHAR(50),
    experience_years INTEGER,

    CONSTRAINT pk_supplier_profiles PRIMARY KEY (id),
    CONSTRAINT uq_supplier_profiles_supplier UNIQUE (supplier_id),
    CONSTRAINT fk_supplier_profiles_supplier
        FOREIGN KEY (supplier_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE supplier_profile_categories
(
    profile_id UUID         NOT NULL,
    category   VARCHAR(100) NOT NULL,
    CONSTRAINT fk_spc_profile
        FOREIGN KEY (profile_id) REFERENCES supplier_profiles (id) ON DELETE CASCADE
);

CREATE TABLE supplier_profile_countries
(
    profile_id   UUID        NOT NULL,
    country_code VARCHAR(10) NOT NULL,
    CONSTRAINT fk_spco_profile
        FOREIGN KEY (profile_id) REFERENCES supplier_profiles (id) ON DELETE CASCADE
);

CREATE TABLE supplier_profile_incoterms
(
    profile_id UUID        NOT NULL,
    incoterm   VARCHAR(10) NOT NULL,
    CONSTRAINT fk_spi_profile
        FOREIGN KEY (profile_id) REFERENCES supplier_profiles (id) ON DELETE CASCADE
);

CREATE TABLE supplier_profile_certifications
(
    profile_id    UUID         NOT NULL,
    certification VARCHAR(100) NOT NULL,
    CONSTRAINT fk_spce_profile
        FOREIGN KEY (profile_id) REFERENCES supplier_profiles (id) ON DELETE CASCADE
);