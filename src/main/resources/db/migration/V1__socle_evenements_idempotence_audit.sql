-- Idempotence : une clé ne peut servir qu'une fois par utilisateur et par opération.
CREATE TABLE idempotency_keys (
    id              UUID PRIMARY KEY,
    user_id         UUID         NOT NULL,
    operation       VARCHAR(50)  NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    request_hash    VARCHAR(64)  NOT NULL,
    resource_id     UUID,
    created_at      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_idempotency UNIQUE (user_id, operation, idempotency_key)
);
CREATE INDEX ix_idempotency_created ON idempotency_keys (created_at);

-- Outbox transactionnelle : l'événement est écrit dans la même transaction que la donnée métier.
CREATE TABLE outbox_events (
    id           UUID PRIMARY KEY,
    seq          BIGINT GENERATED ALWAYS AS IDENTITY,
    type         VARCHAR(60) NOT NULL,
    aggregate_id UUID        NOT NULL,
    user_id      UUID,
    payload      TEXT        NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ
);
CREATE INDEX ix_outbox_pending ON outbox_events (seq) WHERE published_at IS NULL;

-- Déduplication côté consommateur (livraison « au moins une fois »).
CREATE TABLE processed_events (
    consumer     VARCHAR(60) NOT NULL,
    event_id     UUID        NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (consumer, event_id)
);

CREATE TABLE audit_logs (
    id           UUID PRIMARY KEY,
    event_id     UUID        NOT NULL UNIQUE,
    type         VARCHAR(60) NOT NULL,
    aggregate_id UUID        NOT NULL,
    user_id      UUID,
    payload      TEXT        NOT NULL,
    occurred_at  TIMESTAMPTZ NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_audit_occurred ON audit_logs (occurred_at DESC);
