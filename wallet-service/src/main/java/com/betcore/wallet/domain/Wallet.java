package com.betcore.wallet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "wallets")
public class Wallet {
    @Id
    @Column(name = "user_id")
    private UUID userId;
    @Column(name = "available_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal availableBalance;
    @Version
    private Long version;

    protected Wallet() {}
    public Wallet(UUID userId) {
        this.userId = userId;
        this.availableBalance = BigDecimal.ZERO.setScale(2);
    }
    public UUID getUserId() { return userId; }
    public BigDecimal getAvailableBalance() { return availableBalance; }
    public Long getVersion() { return version; }
    public void credit(BigDecimal amount) { availableBalance = availableBalance.add(amount); }
    public void debit(BigDecimal amount) { availableBalance = availableBalance.subtract(amount); }
}
