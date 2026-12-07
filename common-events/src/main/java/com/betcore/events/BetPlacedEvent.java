package com.betcore.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BetPlacedEvent(
        UUID betId,
        UUID userId,
        BigDecimal stake,
        BigDecimal totalOdds,
        BigDecimal potentialPayout,
        Instant placedAt,
        List<SelectionSnapshot> selections
) {
    public record SelectionSnapshot(
            UUID eventId,
            UUID selectionId,
            String marketName,
            String outcome,
            BigDecimal odds
    ) {}
}
