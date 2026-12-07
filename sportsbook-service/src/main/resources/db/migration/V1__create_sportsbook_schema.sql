CREATE TABLE sports_events (
    id UUID PRIMARY KEY,
    sport VARCHAR(40) NOT NULL,
    competition VARCHAR(100) NOT NULL,
    home_team VARCHAR(100) NOT NULL,
    away_team VARCHAR(100) NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('OPEN', 'SUSPENDED', 'SETTLED', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_sports_events_status_start ON sports_events(status, starts_at);

CREATE TABLE market_selections (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL REFERENCES sports_events(id),
    market_name VARCHAR(100) NOT NULL,
    outcome VARCHAR(100) NOT NULL,
    odds NUMERIC(10,4) NOT NULL CHECK (odds > 1.00),
    active BOOLEAN NOT NULL DEFAULT true,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_market_selections_event ON market_selections(event_id);

CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    topic VARCHAR(120) NOT NULL,
    payload TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ
);
CREATE INDEX idx_sportsbook_outbox_unpublished ON outbox_events(created_at) WHERE published_at IS NULL;
