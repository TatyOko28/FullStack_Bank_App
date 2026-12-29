CREATE TABLE customers (
    id              UUID PRIMARY KEY,
    user_id         UUID         NOT NULL UNIQUE REFERENCES users (id),
    first_name      VARCHAR(80)  NOT NULL,
    last_name       VARCHAR(80)  NOT NULL,
    email           VARCHAR(254) NOT NULL,
    phone           VARCHAR(20)  NOT NULL,
    birth_date      DATE         NOT NULL,
    address         VARCHAR(200) NOT NULL,
    city            VARCHAR(100) NOT NULL,
    country         VARCHAR(2)   NOT NULL,
    kyc_status      VARCHAR(20)  NOT NULL CHECK (kyc_status IN ('PENDING', 'VERIFIED', 'REJECTED')),
    kyc_comment     VARCHAR(300),
    kyc_reviewed_by UUID REFERENCES users (id),
    kyc_reviewed_at TIMESTAMPTZ,
    version         BIGINT       NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL
);
CREATE INDEX ix_customers_kyc ON customers (kyc_status, created_at);
