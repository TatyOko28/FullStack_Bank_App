CREATE TABLE fraud_cases (
    id             UUID PRIMARY KEY,
    transaction_id UUID         NOT NULL UNIQUE REFERENCES bank_transactions (id),
    score          INTEGER      NOT NULL CHECK (score BETWEEN 0 AND 100),
    reasons        VARCHAR(500) NOT NULL,
    status         VARCHAR(20)  NOT NULL CHECK (status IN ('OPEN', 'APPROVED', 'REJECTED', 'AUTO_BLOCKED')),
    reviewed_by    UUID REFERENCES users (id),
    reviewed_at    TIMESTAMPTZ,
    comment        VARCHAR(300),
    created_at     TIMESTAMPTZ  NOT NULL
);
CREATE INDEX ix_fraud_status ON fraud_cases (status, created_at);
