package com.betcore.settlement.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "settlement_bets")
public class SettlementBet {
    @Id
    private UUID id;
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal stake;
    @Column(name = "potential_payout", nullable = false, precision = 19, scale = 2)
    private BigDecimal potentialPayout;
    @Column(nullable = false, length = 20)
    private String status;
    @Column(name = "placed_at", nullable = false)
    private Instant placedAt;
    @Column(name = "settled_at")
    private Instant settledAt;
    @OneToMany(mappedBy = "bet", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SettlementSelection> selections = new ArrayList<>();

    protected SettlementBet() {}
    public SettlementBet(UUID id, UUID userId, BigDecimal stake, BigDecimal potentialPayout, Instant placedAt) {
        this.id = id;
        this.userId = userId;
        this.stake = stake;
        this.potentialPayout = potentialPayout;
        this.status = "OPEN";
        this.placedAt = placedAt;
    }
    public void addSelection(SettlementSelection selection) {
        selection.attach(this);
        selections.add(selection);
    }
    public void markWon() { this.status = "WON"; this.settledAt = Instant.now(); }
    public void markLost() { this.status = "LOST"; this.settledAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public BigDecimal getStake() { return stake; }
    public BigDecimal getPotentialPayout() { return potentialPayout; }
    public String getStatus() { return status; }
    public Instant getSettledAt() { return settledAt; }
    public List<SettlementSelection> getSelections() { return selections; }
}
