package com.betcore.betting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "bet_selections")
public class BetSelection {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bet_id", nullable = false)
    private Bet bet;
    @Column(name = "event_id", nullable = false)
    private UUID eventId;
    @Column(name = "selection_id", nullable = false)
    private UUID selectionId;
    @Column(name = "market_name", nullable = false, length = 100)
    private String marketName;
    @Column(nullable = false, length = 100)
    private String outcome;
    @Column(name = "odds_at_placement", nullable = false, precision = 10, scale = 4)
    private BigDecimal oddsAtPlacement;

    protected BetSelection() {}
    public BetSelection(UUID eventId, UUID selectionId, String marketName, String outcome, BigDecimal oddsAtPlacement) {
        this.id = UUID.randomUUID();
        this.eventId = eventId;
        this.selectionId = selectionId;
        this.marketName = marketName;
        this.outcome = outcome;
        this.oddsAtPlacement = oddsAtPlacement;
    }
    void attachTo(Bet bet) { this.bet = bet; }
    public UUID getId() { return id; }
    public UUID getEventId() { return eventId; }
    public UUID getSelectionId() { return selectionId; }
    public String getMarketName() { return marketName; }
    public String getOutcome() { return outcome; }
    public BigDecimal getOddsAtPlacement() { return oddsAtPlacement; }
}
