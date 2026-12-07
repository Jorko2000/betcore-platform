package com.betcore.betting.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class BettingDtos {
    private BettingDtos() {}
    public record CreateBetRequest(@NotNull @DecimalMin("1.00") @DecimalMax("500.00") @Digits(integer = 3, fraction = 2) BigDecimal stake,
                                   @NotEmpty List<UUID> selectionIds) {}
    public record BetSelectionView(UUID eventId, UUID selectionId, String marketName, String outcome, BigDecimal odds) {}
    public record BetView(UUID id, UUID userId, BigDecimal stake, BigDecimal totalOdds, BigDecimal potentialPayout,
                          String status, Instant createdAt, List<BetSelectionView> selections) {}
    public record SelectionQuote(UUID id, UUID eventId, String marketName, String outcome, BigDecimal odds,
                                 boolean active, String eventStatus, Instant startsAt) {}
    public record AmountRequest(BigDecimal amount, String referenceId) {}
}
