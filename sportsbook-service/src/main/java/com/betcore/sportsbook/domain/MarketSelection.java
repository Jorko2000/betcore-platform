package com.betcore.sportsbook.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "market_selections")
public class MarketSelection {
    @Id
    private UUID id;
    @Column(name = "event_id", nullable = false)
    private UUID eventId;
    @Column(name = "market_name", nullable = false, length = 100)
    private String marketName;
    @Column(nullable = false, length = 100)
    private String outcome;
    @Column(nullable = false, precision = 10, scale = 4)
    private BigDecimal odds;
    @Column(nullable = false)
    private boolean active;

    protected MarketSelection() {}

    public MarketSelection(UUID id, UUID eventId, String marketName, String outcome, BigDecimal odds, boolean active) {
        this.id = id;
        this.eventId = eventId;
        this.marketName = marketName;
        this.outcome = outcome;
        this.odds = odds;
        this.active = active;
    }

    public UUID getId() { return id; }
    public UUID getEventId() { return eventId; }
    public String getMarketName() { return marketName; }
    public String getOutcome() { return outcome; }
    public BigDecimal getOdds() { return odds; }
    public boolean isActive() { return active; }
    public void setOdds(BigDecimal odds) { this.odds = odds; }
    public void setActive(boolean active) { this.active = active; }
}
