package com.betcore.sportsbook.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SportsbookDtos {
    private SportsbookDtos() {}

    public record SelectionView(UUID id, String marketName, String outcome, BigDecimal odds, boolean active) implements java.io.Serializable {}
    public record EventView(UUID id, String sport, String competition, String homeTeam, String awayTeam,
                            Instant startsAt, String status, List<SelectionView> selections) implements java.io.Serializable {}
    public record SelectionQuote(UUID id, UUID eventId, String marketName, String outcome,
                                 BigDecimal odds, boolean active, String eventStatus, Instant startsAt) {}
    public record OddsUpdateRequest(@NotNull @DecimalMin("1.01") @DecimalMax("100.00") BigDecimal odds) {}
    public record ResultRequest(@NotNull UUID winningSelectionId) {}
}
