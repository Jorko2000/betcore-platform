package com.betcore.wallet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "wallet_ledger")
public class WalletLedgerEntry {
    @Id
    private UUID id;
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "reference_id", nullable = false, unique = true, length = 120)
    private String referenceId;
    @Column(nullable = false, length = 30)
    private String operation;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(name = "balance_after", nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected WalletLedgerEntry() {}
    public WalletLedgerEntry(UUID userId, String referenceId, String operation, BigDecimal amount, BigDecimal balanceAfter) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.referenceId = referenceId;
        this.operation = operation;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getReferenceId() { return referenceId; }
    public String getOperation() { return operation; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public Instant getCreatedAt() { return createdAt; }
}
