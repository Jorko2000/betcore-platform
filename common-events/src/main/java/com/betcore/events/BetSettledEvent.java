package com.betcore.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BetSettledEvent(UUID betId, UUID userId, String status, BigDecimal payout, Instant settledAt) {}
