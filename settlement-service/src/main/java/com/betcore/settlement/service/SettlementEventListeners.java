package com.betcore.settlement.service;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SettlementEventListeners {
    private final SettlementService settlementService;
    public SettlementEventListeners(SettlementService settlementService) { this.settlementService = settlementService; }

    @KafkaListener(topics = "bet.placed", groupId = "betcore-settlement-v1")
    public void onBetPlaced(String message) throws Exception { settlementService.onBetPlaced(message); }

    @KafkaListener(topics = "event.resulted", groupId = "betcore-settlement-v1")
    public void onEventResult(String message) throws Exception { settlementService.onEventResult(message); }
}
