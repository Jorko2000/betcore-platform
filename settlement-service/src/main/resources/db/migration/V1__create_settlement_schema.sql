CREATE TABLE settlement_bets (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    stake NUMERIC(19,2) NOT NULL,
    potential_payout NUMERIC(19,2) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('OPEN', 'WON', 'LOST')),
    placed_at TIMESTAMPTZ NOT NULL,
    settled_at TIMESTAMPTZ
);
CREATE INDEX idx_settlement_bets_status ON settlement_bets(status);

CREATE TABLE settlement_selections (
    id UUID PRIMARY KEY,
    bet_id UUID NOT NULL REFERENCES settlement_bets(id) ON DELETE CASCADE,
    event_id UUID NOT NULL,
    selection_id UUID NOT NULL,
    market_name VARCHAR(100) NOT NULL,
    outcome VARCHAR(100) NOT NULL,
    odds NUMERIC(10,4) NOT NULL,
    result VARCHAR(20) NOT NULL CHECK (result IN ('PENDING', 'WON', 'LOST'))
);
CREATE INDEX idx_settlement_selections_event ON settlement_selections(event_id);

CREATE TABLE event_results (
    event_id UUID PRIMARY KEY,
    winning_selection_id UUID NOT NULL,
    declared_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE settlement_outbox (
    id UUID PRIMARY KEY,
    topic VARCHAR(120) NOT NULL,
    payload TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ
);
CREATE INDEX idx_settlement_outbox_unpublished ON settlement_outbox(created_at) WHERE published_at IS NULL;
