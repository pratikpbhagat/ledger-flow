-- Reference data: accounts known to the system.
CREATE TABLE accounts (
    id             BIGSERIAL PRIMARY KEY,
    account_number VARCHAR(64) NOT NULL,
    name           VARCHAR(255) NOT NULL,
    currency       CHAR(3) NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_accounts_account_number UNIQUE (account_number)
);

-- Reference data: FX rates used by the Enrichment Service to normalize to USD.
CREATE TABLE exchange_rates (
    id            BIGSERIAL PRIMARY KEY,
    from_currency CHAR(3) NOT NULL,
    to_currency   CHAR(3) NOT NULL,
    rate          NUMERIC(18, 8) NOT NULL,
    as_of_date    DATE NOT NULL,
    CONSTRAINT uq_exchange_rates_pair_date UNIQUE (from_currency, to_currency, as_of_date)
);

-- What the Reconciliation Service matches enriched transactions against.
CREATE TABLE expected_ledger_entries (
    id               BIGSERIAL PRIMARY KEY,
    transaction_id   VARCHAR(64),
    account_id       BIGINT NOT NULL REFERENCES accounts (id),
    expected_amount  NUMERIC(18, 2) NOT NULL,
    expected_currency CHAR(3) NOT NULL,
    status           VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    CONSTRAINT uq_expected_ledger_entries_transaction_id UNIQUE (transaction_id)
);

CREATE INDEX idx_expected_ledger_entries_account_id ON expected_ledger_entries (account_id);

-- System of record: final reconciled state. The unique constraint on transaction_id is the
-- second line of defense for idempotency (the first being each service's own existence check
-- before writing) - at-least-once delivery from SQS makes redelivery inevitable.
CREATE TABLE reconciled_transactions (
    id                 BIGSERIAL PRIMARY KEY,
    transaction_id     VARCHAR(64) NOT NULL,
    account_id         BIGINT NOT NULL REFERENCES accounts (id),
    amount             NUMERIC(18, 2) NOT NULL,
    currency           CHAR(3) NOT NULL,
    amount_usd         NUMERIC(18, 2) NOT NULL,
    status             VARCHAR(32) NOT NULL,
    discrepancy_detail TEXT,
    reconciled_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_reconciled_transactions_transaction_id UNIQUE (transaction_id),
    CONSTRAINT ck_reconciled_transactions_status CHECK (status IN ('MATCHED', 'DISCREPANCY', 'UNMATCHED'))
);

CREATE TABLE rejected_transactions (
    id             BIGSERIAL PRIMARY KEY,
    transaction_id VARCHAR(64) NOT NULL,
    raw_payload    JSONB NOT NULL,
    reason_code    VARCHAR(64) NOT NULL,
    reason_message TEXT,
    rejected_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_rejected_transactions_transaction_id UNIQUE (transaction_id)
);
