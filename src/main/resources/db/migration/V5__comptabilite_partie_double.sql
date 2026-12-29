CREATE TABLE ledger_accounts (
    id         UUID PRIMARY KEY,
    code       VARCHAR(60)  NOT NULL UNIQUE,
    name       VARCHAR(150) NOT NULL,
    type       VARCHAR(20)  NOT NULL CHECK (type IN ('ASSET', 'LIABILITY', 'EQUITY', 'INCOME', 'EXPENSE')),
    currency   VARCHAR(3)   NOT NULL,
    account_id UUID UNIQUE REFERENCES accounts (id),
    created_at TIMESTAMPTZ  NOT NULL
);

CREATE TABLE journal_entries (
    id          UUID PRIMARY KEY,
    reference   VARCHAR(40)  NOT NULL UNIQUE,
    description VARCHAR(200) NOT NULL,
    currency    VARCHAR(3)   NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL
);

CREATE TABLE journal_lines (
    id                UUID PRIMARY KEY,
    journal_entry_id  UUID           NOT NULL REFERENCES journal_entries (id),
    ledger_account_id UUID           NOT NULL REFERENCES ledger_accounts (id),
    direction         VARCHAR(6)     NOT NULL CHECK (direction IN ('DEBIT', 'CREDIT')),
    amount            NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    created_at        TIMESTAMPTZ    NOT NULL
);
CREATE INDEX ix_lines_entry ON journal_lines (journal_entry_id);
CREATE INDEX ix_lines_ledger ON journal_lines (ledger_account_id);

-- Total débit = total crédit, contrôlé par la base au COMMIT.
CREATE FUNCTION assert_journal_entry_balanced() RETURNS TRIGGER AS $$
DECLARE
    diff NUMERIC(19, 2);
BEGIN
    SELECT COALESCE(SUM(CASE direction WHEN 'DEBIT' THEN amount ELSE -amount END), 0)
      INTO diff FROM journal_lines WHERE journal_entry_id = NEW.journal_entry_id;
    IF diff <> 0 THEN
        RAISE EXCEPTION 'Ecriture % desequilibree (ecart %)', NEW.journal_entry_id, diff
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE CONSTRAINT TRIGGER trg_journal_balanced
    AFTER INSERT ON journal_lines DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION assert_journal_entry_balanced();

-- Le journal est en ajout seul : une erreur se corrige par une écriture inverse.
CREATE FUNCTION forbid_journal_change() RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Le journal comptable est immuable (% sur %)', TG_OP, TG_TABLE_NAME;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_entries_immutable BEFORE UPDATE OR DELETE ON journal_entries
    FOR EACH ROW EXECUTE FUNCTION forbid_journal_change();
CREATE TRIGGER trg_lines_immutable BEFORE UPDATE OR DELETE ON journal_lines
    FOR EACH ROW EXECUTE FUNCTION forbid_journal_change();

-- Plan comptable interne de la banque, par devise.
INSERT INTO ledger_accounts (id, code, name, type, currency, created_at)
SELECT gen_random_uuid(), a.code || '-' || c.currency, a.name || ' ' || c.currency, a.type, c.currency, now()
FROM (VALUES ('CASH', 'Caisse', 'ASSET'),
             ('LOANS_RECEIVABLE', 'Prets a la clientele', 'ASSET'),
             ('CARD_SETTLEMENT', 'Reglements cartes a payer', 'LIABILITY'),
             ('INTEREST_INCOME', 'Produits d''interets', 'INCOME')) AS a (code, name, type)
CROSS JOIN (VALUES ('EUR'), ('USD'), ('GBP')) AS c (currency);
