package com.betcore.settlement.domain;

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
@Table(name = "settlement_selections")
public class SettlementSelection {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bet_id", nullable = false)
    private SettlementBet bet;
    @Column(name = "event_id", nullable = false)
    private UUID eventId;
    @Column(name = "selection_id", nullable = false)
    private UUID selectionId;
    @Column(name = "market_name", nullable = false, length = 100)
    private String marketName;
    @Column(nullable = false, length = 100)
    private String outcome;
    @Column(nullable = false, precision = 10, scale = 4)
    private BigDecimal odds;
    @Column(nullable = false, length = 20)
    private String result;

    protected SettlementSelection() {}
    public SettlementSelection(UUID eventId, UUID selectionId, String marketName, String outcome, BigDecimal odds) {
        this.id = UUID.randomUUID();
        this.eventId = eventId;
        this.selectionId = selectionId;
        this.marketName = marketName;
        this.outcome = outcome;
        this.odds = odds;
        this.result = "PENDING";
    }
    void attach(SettlementBet bet) { this.bet = bet; }
    public void markWon() { this.result = "WON"; }
    public void markLost() { this.result = "LOST"; }
    public UUID getEventId() { return eventId; }
    public UUID getSelectionId() { return selectionId; }
    public String getResult() { return result; }
    public SettlementBet getBet() { return bet; }
}
