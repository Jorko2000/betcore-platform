package com.betcore.settlement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "event_results")
public class EventResult {
    @Id
    @Column(name = "event_id")
    private UUID eventId;
    @Column(name = "winning_selection_id", nullable = false)
    private UUID winningSelectionId;
    @Column(name = "declared_at", nullable = false)
    private Instant declaredAt;
    protected EventResult() {}
    public EventResult(UUID eventId, UUID winningSelectionId, Instant declaredAt) {
        this.eventId = eventId;
        this.winningSelectionId = winningSelectionId;
        this.declaredAt = declaredAt;
    }
    public UUID getEventId() { return eventId; }
    public UUID getWinningSelectionId() { return winningSelectionId; }
}
