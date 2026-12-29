CREATE SEQUENCE account_number_seq START WITH 10000001;

CREATE TABLE accounts (
    id            UUID PRIMARY KEY,
    customer_id   UUID           NOT NULL REFERENCES customers (id),
    owner_user_id UUID           NOT NULL REFERENCES users (id),
    iban          VARCHAR(34)    NOT NULL UNIQUE,
    type          VARCHAR(20)    NOT NULL CHECK (type IN ('CHECKING', 'SAVINGS')),
    currency      VARCHAR(3)     NOT NULL CHECK (currency IN ('EUR', 'USD', 'GBP')),
    status        VARCHAR(20)    NOT NULL CHECK (status IN ('ACTIVE', 'FROZEN', 'CLOSED')),
    balance       NUMERIC(19, 2) NOT NULL DEFAULT 0,
    held_amount   NUMERIC(19, 2) NOT NULL DEFAULT 0,
    version       BIGINT         NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ    NOT NULL,
    -- Dernier rempart : la base refuse un découvert même si le code se trompe.
    CONSTRAINT ck_accounts_balance CHECK (balance >= 0),
    CONSTRAINT ck_accounts_hold CHECK (held_amount >= 0 AND held_amount <= balance),
    CONSTRAINT ck_accounts_closed CHECK (status <> 'CLOSED' OR balance = 0)
);
CREATE INDEX ix_accounts_owner ON accounts (owner_user_id);
CREATE INDEX ix_accounts_customer ON accounts (customer_id);
