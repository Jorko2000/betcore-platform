package com.betcore.settlement.service;

import com.betcore.settlement.domain.SettlementOutboxEvent;
import com.betcore.settlement.repository.SettlementOutboxRepository;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.concurrent.TimeUnit;

@Component
public class SettlementOutboxPublisher {
    private final SettlementOutboxRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    public SettlementOutboxPublisher(SettlementOutboxRepository repository, KafkaTemplate<String, String> kafkaTemplate) {
        this.repository = repository; this.kafkaTemplate = kafkaTemplate;
    }
    @Scheduled(fixedDelayString = "${outbox.poll-delay-ms:1000}")
    @Transactional
    public void publishPending() {
        for (SettlementOutboxEvent event : repository.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc()) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getId().toString(), event.getPayload()).get(5, TimeUnit.SECONDS);
                event.markPublished();
            } catch (Exception ignored) { break; }
        }
    }
}
