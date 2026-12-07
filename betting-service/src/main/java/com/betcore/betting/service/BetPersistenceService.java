package com.betcore.betting.service;

import com.betcore.betting.domain.Bet;
import com.betcore.betting.domain.OutboxEvent;
import com.betcore.betting.repository.BetRepository;
import com.betcore.betting.repository.OutboxEventRepository;
import com.betcore.events.BetPlacedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class BetPersistenceService {
    private final BetRepository betRepository;
    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;
    public BetPersistenceService(BetRepository betRepository, OutboxEventRepository outboxRepository, ObjectMapper objectMapper) {
        this.betRepository = betRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Bet saveAndCreateOutbox(Bet bet, BetPlacedEvent event) {
        Bet saved = betRepository.save(bet);
        try {
            outboxRepository.save(new OutboxEvent("bet.placed", objectMapper.writeValueAsString(event)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize bet event", e);
        }
        return saved;
    }
}
