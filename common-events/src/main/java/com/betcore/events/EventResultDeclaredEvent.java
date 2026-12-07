package com.betcore.events;

import java.time.Instant;
import java.util.UUID;

public record EventResultDeclaredEvent(
        UUID eventId,
        UUID winningSelectionId,
        Instant declaredAt
) {}
