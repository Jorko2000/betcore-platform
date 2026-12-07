package com.betcore.settlement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "settlement_outbox")
public class SettlementOutboxEvent {
    @Id private UUID id;
    @Column(nullable = false, length = 120) private String topic;
    @Column(nullable = false, columnDefinition = "text") private String payload;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "published_at") private Instant publishedAt;
    protected SettlementOutboxEvent() {}
    public SettlementOutboxEvent(String topic, String payload) {
        this.id = UUID.randomUUID(); this.topic = topic; this.payload = payload; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public String getTopic() { return topic; }
    public String getPayload() { return payload; }
    public void markPublished() { this.publishedAt = Instant.now(); }
}
