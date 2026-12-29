CREATE TABLE bank_transactions (
    id                     UUID PRIMARY KEY,
    reference              VARCHAR(40)    NOT NULL UNIQUE,
    type                   VARCHAR(30)    NOT NULL,
    status                 VARCHAR(20)    NOT NULL CHECK (status IN ('PENDING_REVIEW', 'COMPLETED', 'REJECTED')),
    source_account_id      UUID REFERENCES accounts (id),
    source_iban            VARCHAR(34),
    destination_account_id UUID REFERENCES accounts (id),
    destination_iban       VARCHAR(34),
    card_id                UUID,
    amount                 NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    currency               VARCHAR(3)     NOT NULL,
    description            VARCHAR(200)   NOT NULL,
    failure_reason         VARCHAR(300),
    initiated_by           UUID           NOT NULL,
    journal_entry_id       UUID REFERENCES journal_entries (id),
    completed_at           TIMESTAMPTZ,
    version                BIGINT         NOT NULL DEFAULT 0,
    created_at             TIMESTAMPTZ    NOT NULL,
    CONSTRAINT ck_tx_accounts CHECK (source_account_id IS NOT NULL OR destination_account_id IS NOT NULL),
    CONSTRAINT ck_tx_posted CHECK ((status = 'COMPLETED') = (journal_entry_id IS NOT NULL))
);
CREATE INDEX ix_tx_source ON bank_transactions (source_account_id, created_at DESC);
CREATE INDEX ix_tx_destination ON bank_transactions (destination_account_id, created_at DESC);
CREATE INDEX ix_tx_card ON bank_transactions (card_id, created_at) WHERE card_id IS NOT NULL;
CREATE INDEX ix_tx_created ON bank_transactions (created_at);
