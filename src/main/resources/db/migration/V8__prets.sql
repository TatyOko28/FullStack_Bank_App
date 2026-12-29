CREATE TABLE loans (
    id                    UUID PRIMARY KEY,
    reference             VARCHAR(40)    NOT NULL UNIQUE,
    user_id               UUID           NOT NULL REFERENCES users (id),
    account_id            UUID           NOT NULL REFERENCES accounts (id),
    product               VARCHAR(20)    NOT NULL CHECK (product IN ('PERSONAL', 'AUTO', 'MORTGAGE')),
    principal             NUMERIC(19, 2) NOT NULL CHECK (principal > 0),
    currency              VARCHAR(3)     NOT NULL,
    annual_rate           NUMERIC(6, 3)  NOT NULL CHECK (annual_rate >= 0),
    term_months           INTEGER        NOT NULL CHECK (term_months > 0),
    monthly_payment       NUMERIC(19, 2) NOT NULL,
    outstanding_principal NUMERIC(19, 2) NOT NULL CHECK (outstanding_principal >= 0),
    status                VARCHAR(20)    NOT NULL CHECK (status IN ('PENDING', 'ACTIVE', 'REJECTED', 'PAID_OFF')),
    purpose               VARCHAR(200)   NOT NULL,
    decided_by            UUID REFERENCES users (id),
    decided_at            TIMESTAMPTZ,
    rejection_reason      VARCHAR(300),
    version               BIGINT         NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ    NOT NULL
);
CREATE INDEX ix_loans_user ON loans (user_id);
CREATE INDEX ix_loans_status ON loans (status, created_at);

CREATE TABLE loan_installments (
    id             UUID PRIMARY KEY,
    loan_id        UUID           NOT NULL REFERENCES loans (id),
    number         INTEGER        NOT NULL,
    due_date       DATE           NOT NULL,
    principal      NUMERIC(19, 2) NOT NULL CHECK (principal >= 0),
    interest       NUMERIC(19, 2) NOT NULL CHECK (interest >= 0),
    status         VARCHAR(20)    NOT NULL CHECK (status IN ('PENDING', 'OVERDUE', 'PAID')),
    paid_at        TIMESTAMPTZ,
    transaction_id UUID REFERENCES bank_transactions (id),
    created_at     TIMESTAMPTZ    NOT NULL,
    CONSTRAINT uk_installment UNIQUE (loan_id, number)
);
CREATE INDEX ix_installments_due ON loan_installments (due_date) WHERE status <> 'PAID';
