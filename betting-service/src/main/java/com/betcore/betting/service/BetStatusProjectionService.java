package com.betcore.betting.service;

import com.betcore.betting.domain.Bet;
import com.betcore.betting.repository.BetRepository;
import com.betcore.events.BetSettledEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BetStatusProjectionService {
    private final BetRepository repository;
    private final ObjectMapper objectMapper;
    public BetStatusProjectionService(BetRepository repository, ObjectMapper objectMapper) {
        this.repository = repository; this.objectMapper = objectMapper;
    }
    @Transactional
    public void apply(String payload) throws Exception {
        BetSettledEvent event = objectMapper.readValue(payload, BetSettledEvent.class);
        Bet bet = repository.findById(event.betId()).orElse(null);
        if (bet != null) {
            bet.markSettled(event.status());
            repository.save(bet);
        }
    }
}
