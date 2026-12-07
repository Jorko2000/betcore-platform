package com.betcore.settlement.service;

import com.betcore.events.BetPlacedEvent;
import com.betcore.events.EventResultDeclaredEvent;
import com.betcore.settlement.client.WalletClient;
import com.betcore.settlement.domain.EventResult;
import com.betcore.settlement.domain.SettlementBet;
import com.betcore.settlement.domain.SettlementSelection;
import com.betcore.settlement.domain.SettlementOutboxEvent;
import com.betcore.settlement.repository.SettlementOutboxRepository;
import com.betcore.events.BetSettledEvent;
import com.betcore.settlement.repository.EventResultRepository;
import com.betcore.settlement.repository.SettlementBetRepository;
import com.betcore.settlement.repository.SettlementSelectionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class SettlementService {
    private final SettlementBetRepository betRepository;
    private final SettlementSelectionRepository selectionRepository;
    private final EventResultRepository resultRepository;
    private final WalletClient walletClient;
    private final ObjectMapper objectMapper;
    private final SettlementOutboxRepository outboxRepository;

    public SettlementService(SettlementBetRepository betRepository, SettlementSelectionRepository selectionRepository,
                              EventResultRepository resultRepository, WalletClient walletClient, ObjectMapper objectMapper,
                              SettlementOutboxRepository outboxRepository) {
        this.betRepository = betRepository;
        this.selectionRepository = selectionRepository;
        this.resultRepository = resultRepository;
        this.walletClient = walletClient;
        this.objectMapper = objectMapper;
        this.outboxRepository = outboxRepository;
    }

    @Transactional
    public void onBetPlaced(String json) throws Exception {
        BetPlacedEvent event = objectMapper.readValue(json, BetPlacedEvent.class);
        if (betRepository.existsById(event.betId())) return;
        SettlementBet bet = new SettlementBet(event.betId(), event.userId(), event.stake(), event.potentialPayout(), event.placedAt());
        event.selections().forEach(s -> bet.addSelection(new SettlementSelection(
                s.eventId(), s.selectionId(), s.marketName(), s.outcome(), s.odds())));
        SettlementBet persistedBet = betRepository.save(bet);
        // Results can arrive before the bet event. Reconcile any result already persisted for these events.
        for (var selection : persistedBet.getSelections()) {
            resultRepository.findById(selection.getEventId()).ifPresent(result -> applyResult(selection, result));
        }
        evaluateAndSettle(persistedBet);
    }

    @Transactional
    public void onEventResult(String json) throws Exception {
        EventResultDeclaredEvent event = objectMapper.readValue(json, EventResultDeclaredEvent.class);
        resultRepository.save(new EventResult(event.eventId(), event.winningSelectionId(), event.declaredAt()));
        List<UUID> affectedBetIds = selectionRepository.findAllByEventId(event.eventId()).stream()
                .map(selection -> selection.getBet().getId()).distinct().toList();
        EventResult persistedResult = resultRepository.getReferenceById(event.eventId());
        for (UUID betId : affectedBetIds) {
            // Serialize settlement decisions per bet so two different event results cannot both pay an accumulator.
            SettlementBet bet = betRepository.findByIdForUpdate(betId).orElse(null);
            if (bet == null) continue;
            bet.getSelections().stream().filter(selection -> selection.getEventId().equals(event.eventId()))
                    .forEach(selection -> applyResult(selection, persistedResult));
            evaluateAndSettle(bet);
        }
    }

    private void applyResult(SettlementSelection selection, EventResult result) {
        if (!"PENDING".equals(selection.getResult())) return;
        if (selection.getSelectionId().equals(result.getWinningSelectionId())) selection.markWon();
        else selection.markLost();
    }

    private void evaluateAndSettle(SettlementBet bet) {
        if (!"OPEN".equals(bet.getStatus())) return;
        boolean hasLoss = bet.getSelections().stream().anyMatch(s -> "LOST".equals(s.getResult()));
        if (hasLoss) {
            bet.markLost();
            createSettledOutbox(bet, "LOST", java.math.BigDecimal.ZERO.setScale(2));
            return;
        }
        boolean allWon = !bet.getSelections().isEmpty() && bet.getSelections().stream().allMatch(s -> "WON".equals(s.getResult()));
        if (allWon) {
            // Wallet's unique reference protects this side effect if Kafka redelivers the message.
            walletClient.payout(bet.getUserId(), bet.getId(), bet.getPotentialPayout());
            bet.markWon();
            createSettledOutbox(bet, "WON", bet.getPotentialPayout());
        }
    }


    private void createSettledOutbox(SettlementBet bet, String status, java.math.BigDecimal payout) {
        try {
            BetSettledEvent event = new BetSettledEvent(bet.getId(), bet.getUserId(), status, payout, bet.getSettledAt());
            outboxRepository.save(new SettlementOutboxEvent("bet.settled", objectMapper.writeValueAsString(event)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize settlement event", e);
        }
    }

    @Transactional(readOnly = true)
    public SettlementStatus getStatus(UUID betId) {
        SettlementBet bet = betRepository.findWithSelectionsById(betId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Settlement not found"));
        return new SettlementStatus(bet.getId(), bet.getStatus(), "WON".equals(bet.getStatus()) ? bet.getPotentialPayout() : java.math.BigDecimal.ZERO.setScale(2), bet.getSettledAt());
    }

    public record SettlementStatus(UUID betId, String status, java.math.BigDecimal payout, java.time.Instant settledAt) {}
}
