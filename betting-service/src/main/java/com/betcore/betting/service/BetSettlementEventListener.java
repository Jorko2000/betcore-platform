package com.betcore.betting.service;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class BetSettlementEventListener {
    private final BetStatusProjectionService service;
    public BetSettlementEventListener(BetStatusProjectionService service) { this.service = service; }
    @KafkaListener(topics = "bet.settled", groupId = "betcore-betting-status-v1")
    public void onSettled(String payload) throws Exception { service.apply(payload); }
}
