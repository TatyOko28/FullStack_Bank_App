-- Ni le numéro complet ni le cryptogramme ne sont stockés.
CREATE TABLE cards (
    id          UUID PRIMARY KEY,
    user_id     UUID           NOT NULL REFERENCES users (id),
    account_id  UUID           NOT NULL REFERENCES accounts (id),
    type        VARCHAR(20)    NOT NULL CHECK (type IN ('VIRTUAL', 'PHYSICAL')),
    holder_name VARCHAR(161)   NOT NULL,
    last4       VARCHAR(4)     NOT NULL,
    pan_hmac    VARCHAR(64)    NOT NULL UNIQUE,
    expires_on  DATE           NOT NULL,
    daily_limit NUMERIC(19, 2) NOT NULL CHECK (daily_limit > 0),
    status      VARCHAR(20)    NOT NULL CHECK (status IN ('ACTIVE', 'FROZEN', 'BLOCKED')),
    version     BIGINT         NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ    NOT NULL
);
CREATE INDEX ix_cards_user ON cards (user_id);
ALTER TABLE bank_transactions ADD CONSTRAINT fk_tx_card FOREIGN KEY (card_id) REFERENCES cards (id);
