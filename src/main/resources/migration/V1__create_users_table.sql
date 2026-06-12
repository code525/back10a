-- =============================================
-- V1__create_users_table.sql
-- Initial schema: users table
-- =============================================

CREATE TABLE IF NOT EXISTS users
(
    id           UUID                        NOT NULL DEFAULT gen_random_uuid(),
    first_name   VARCHAR(100)                NOT NULL,
    last_name    VARCHAR(100)                NOT NULL,
    email        VARCHAR(255)                NOT NULL,
    password     VARCHAR(255)                NOT NULL,
    role         VARCHAR(20)                 NOT NULL,
    status       VARCHAR(20)                 NOT NULL DEFAULT 'PENDING',
    company_name VARCHAR(255),
    phone_number VARCHAR(50),
    created_at   TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'BUYER', 'SUPPLIER')),
    CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'PENDING', 'SUSPENDED'))
    );

CREATE INDEX IF NOT EXISTS idx_users_email ON users (email);
CREATE INDEX IF NOT EXISTS idx_users_role ON users (role);
CREATE INDEX IF NOT EXISTS idx_users_status ON users (status);
CREATE INDEX IF NOT EXISTS idx_users_created_at ON users (created_at DESC);

-- Default admin user (password: Admin@1234)
INSERT INTO users (id, first_name, last_name, email, password, role, status, created_at, updated_at)
VALUES (
           gen_random_uuid(),
           'System',
           'Admin',
           'admin@rfq.com',
           '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
           'ADMIN',
           'ACTIVE',
           NOW(),
           NOW()
       ) ON CONFLICT (email) DO NOTHING;