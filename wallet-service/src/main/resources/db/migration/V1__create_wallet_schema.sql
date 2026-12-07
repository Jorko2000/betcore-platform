CREATE TABLE wallets (
    user_id UUID PRIMARY KEY,
    available_balance NUMERIC(19,2) NOT NULL DEFAULT 0 CHECK (available_balance >= 0),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE wallet_ledger (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES wallets(user_id),
    reference_id VARCHAR(120) NOT NULL UNIQUE,
    operation VARCHAR(30) NOT NULL CHECK (operation IN ('DEMO_CREDIT', 'STAKE_RESERVE', 'STAKE_RELEASE', 'BET_PAYOUT')),
    amount NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    balance_after NUMERIC(19,2) NOT NULL CHECK (balance_after >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_wallet_ledger_user_created ON wallet_ledger(user_id, created_at DESC);

-- Reporting/reconciliation function: independently recompute the available balance from immutable ledger rows.
CREATE OR REPLACE FUNCTION fn_wallet_ledger_balance(p_user_id UUID)
RETURNS NUMERIC(19,2)
LANGUAGE SQL
STABLE
AS $$
    SELECT COALESCE(SUM(CASE WHEN operation = 'STAKE_RESERVE' THEN -amount ELSE amount END), 0)::NUMERIC(19,2)
    FROM wallet_ledger
    WHERE user_id = p_user_id;
$$;
