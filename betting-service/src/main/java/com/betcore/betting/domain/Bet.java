package com.betcore.betting.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "bets", uniqueConstraints = @UniqueConstraint(name = "uk_bet_user_idempotency", columnNames = {"user_id", "idempotency_key"}))
public class Bet {
    @Id
    private UUID id;
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal stake;
    @Column(name = "total_odds", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalOdds;
    @Column(name = "potential_payout", nullable = false, precision = 19, scale = 2)
    private BigDecimal potentialPayout;
    @Column(nullable = false, length = 20)
    private String status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @OneToMany(mappedBy = "bet", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BetSelection> selections = new ArrayList<>();

    protected Bet() {}
    public Bet(UUID id, UUID userId, String idempotencyKey, BigDecimal stake, BigDecimal totalOdds,
               BigDecimal potentialPayout, List<BetSelection> selections) {
        this.id = id;
        this.userId = userId;
        this.idempotencyKey = idempotencyKey;
        this.stake = stake;
        this.totalOdds = totalOdds;
        this.potentialPayout = potentialPayout;
        this.status = "OPEN";
        this.createdAt = Instant.now();
        selections.forEach(this::addSelection);
    }
    private void addSelection(BetSelection selection) {
        selection.attachTo(this);
        selections.add(selection);
    }
    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public BigDecimal getStake() { return stake; }
    public BigDecimal getTotalOdds() { return totalOdds; }
    public BigDecimal getPotentialPayout() { return potentialPayout; }
    public String getStatus() { return status; }
    public void markSettled(String status) { if ("WON".equals(status) || "LOST".equals(status) || "VOID".equals(status)) this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public List<BetSelection> getSelections() { return selections; }
}
