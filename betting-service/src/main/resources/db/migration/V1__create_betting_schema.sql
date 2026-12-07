CREATE TABLE bets (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    stake NUMERIC(19,2) NOT NULL CHECK (stake > 0),
    total_odds NUMERIC(19,4) NOT NULL CHECK (total_odds > 1),
    potential_payout NUMERIC(19,2) NOT NULL CHECK (potential_payout >= 0),
    status VARCHAR(20) NOT NULL CHECK (status IN ('OPEN', 'WON', 'LOST', 'VOID')),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_bet_user_idempotency UNIQUE (user_id, idempotency_key)
);
CREATE INDEX idx_bets_user_created ON bets(user_id, created_at DESC);

CREATE TABLE bet_selections (
    id UUID PRIMARY KEY,
    bet_id UUID NOT NULL REFERENCES bets(id) ON DELETE CASCADE,
    event_id UUID NOT NULL,
    selection_id UUID NOT NULL,
    market_name VARCHAR(100) NOT NULL,
    outcome VARCHAR(100) NOT NULL,
    odds_at_placement NUMERIC(10,4) NOT NULL CHECK (odds_at_placement > 1)
);
CREATE INDEX idx_bet_selections_event ON bet_selections(event_id);

CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    topic VARCHAR(120) NOT NULL,
    payload TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ
);
CREATE INDEX idx_outbox_unpublished ON outbox_events(created_at) WHERE published_at IS NULL;
