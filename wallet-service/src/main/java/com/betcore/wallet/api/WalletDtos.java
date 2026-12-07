package com.betcore.wallet.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class WalletDtos {
    private WalletDtos() {}
    public record AmountRequest(@NotNull @DecimalMin("0.01") @DecimalMax("1000000000.00") @Digits(integer = 10, fraction = 2) BigDecimal amount,
                                @NotBlank String referenceId) {}
    public record BalanceResponse(UUID userId, BigDecimal availableBalance, String currency, Long version) implements java.io.Serializable {}
    public record LedgerEntryView(String referenceId, String operation, BigDecimal amount,
                                  BigDecimal balanceAfter, Instant createdAt) {}
    public record WalletDetails(BalanceResponse balance, List<LedgerEntryView> entries) {}
}
