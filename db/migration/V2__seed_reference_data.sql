-- Synthetic reference data for local development / demoing the pipeline end to end.
-- No real account holders, institutions, or business data.

INSERT INTO accounts (account_number, name, currency) VALUES
    ('ACC-1001', 'Aster Trading LLC', 'USD'),
    ('ACC-1002', 'Blue Harbor Imports', 'EUR'),
    ('ACC-1003', 'Cascade Freight Co', 'GBP'),
    ('ACC-1004', 'Driftwood Logistics', 'USD'),
    ('ACC-1005', 'Ember & Vine Retail', 'JPY');

INSERT INTO exchange_rates (from_currency, to_currency, rate, as_of_date) VALUES
    ('USD', 'USD', 1.00000000, CURRENT_DATE),
    ('EUR', 'USD', 1.08500000, CURRENT_DATE),
    ('GBP', 'USD', 1.27000000, CURRENT_DATE),
    ('JPY', 'USD', 0.00640000, CURRENT_DATE);

-- Expected ledger entries the Reconciliation Service will try to match incoming transactions
-- against. transaction_id is left NULL until a matching transaction arrives; TXN-SEED-2 and
-- TXN-SEED-3 are pre-linked so a submitted transaction with that id can be reconciled directly,
-- and TXN-SEED-3's expected amount deliberately differs from what a demo submission would send,
-- to exercise the DISCREPANCY path.
INSERT INTO expected_ledger_entries (transaction_id, account_id, expected_amount, expected_currency, status) VALUES
    (NULL,         (SELECT id FROM accounts WHERE account_number = 'ACC-1001'), 250.00,   'USD', 'PENDING'),
    ('TXN-SEED-2', (SELECT id FROM accounts WHERE account_number = 'ACC-1002'), 1000.00,  'EUR', 'PENDING'),
    ('TXN-SEED-3', (SELECT id FROM accounts WHERE account_number = 'ACC-1003'), 500.00,   'GBP', 'PENDING');
