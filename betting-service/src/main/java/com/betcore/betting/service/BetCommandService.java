package com.betcore.betting.service;

import com.betcore.betting.api.BettingDtos;
import com.betcore.betting.client.SportsbookClient;
import com.betcore.betting.client.WalletClient;
import com.betcore.betting.domain.Bet;
import com.betcore.betting.domain.BetSelection;
import com.betcore.betting.repository.BetRepository;
import com.betcore.events.BetPlacedEvent;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
public class BetCommandService {
    private final BetRepository betRepository;
    private final SportsbookClient sportsbookClient;
    private final WalletClient walletClient;
    private final OddsCalculator oddsCalculator;
    private final BetPersistenceService persistenceService;
    private final IdempotencyLockService idempotencyLock;

    public BetCommandService(BetRepository betRepository, SportsbookClient sportsbookClient, WalletClient walletClient,
                             OddsCalculator oddsCalculator, BetPersistenceService persistenceService,
                             IdempotencyLockService idempotencyLock) {
        this.betRepository = betRepository;
        this.sportsbookClient = sportsbookClient;
        this.walletClient = walletClient;
        this.oddsCalculator = oddsCalculator;
        this.persistenceService = persistenceService;
        this.idempotencyLock = idempotencyLock;
    }

    public BettingDtos.BetView place(UUID userId, String idempotencyKey, BettingDtos.CreateBetRequest request) {
        validateIdempotencyKey(idempotencyKey);
        String token = UUID.randomUUID().toString();
        if (!idempotencyLock.acquire(userId, idempotencyKey, token)) {
            // Another request is processing the same logical command. Return its result if committed;
            // otherwise return a retryable conflict rather than reserving the stake twice.
            for (int attempt = 0; attempt < 20; attempt++) {
                var completed = betRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
                if (completed.isPresent()) return toView(completed.get());
                try { Thread.sleep(100); }
                catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Interrupted while waiting for the original bet request");
                }
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A request with this idempotency key is still processing; retry with the same key");
        }
        try {
            return betRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey)
                    .map(this::toView)
                    .orElseGet(() -> createNewBet(userId, idempotencyKey, request));
        } finally {
            idempotencyLock.release(userId, idempotencyKey, token);
        }
    }

    private BettingDtos.BetView createNewBet(UUID userId, String idempotencyKey, BettingDtos.CreateBetRequest request) {
        if (request.selectionIds().size() > 10) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A bet can contain at most 10 selections");
        if (new HashSet<>(request.selectionIds()).size() != request.selectionIds().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duplicate selections are not allowed");
        }
        BigDecimal stake = request.stake().setScale(2);
        List<BettingDtos.SelectionQuote> quotes = request.selectionIds().stream().map(sportsbookClient::getQuote).toList();
        Instant now = Instant.now();
        for (var quote : quotes) {
            if (!quote.active() || !"OPEN".equals(quote.eventStatus()) || !quote.startsAt().isAfter(now)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "One or more selections are no longer available");
            }
        }
        if (quotes.stream().map(BettingDtos.SelectionQuote::eventId).distinct().count() != quotes.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only one selection per event is allowed in this demo");
        }
        BigDecimal totalOdds;
        try {
            totalOdds = oddsCalculator.totalOdds(quotes.stream().map(BettingDtos.SelectionQuote::odds).toList());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
        BigDecimal potentialPayout = oddsCalculator.potentialPayout(stake, totalOdds);
        UUID betId = UUID.nameUUIDFromBytes((userId + ":" + idempotencyKey).getBytes(StandardCharsets.UTF_8));

        // Reserve first, then commit bet + outbox atomically. If persistence fails, compensate the reservation.
        walletClient.reserve(userId, betId, stake);
        try {
            List<BetSelection> selections = quotes.stream().map(q -> new BetSelection(
                    q.eventId(), q.id(), q.marketName(), q.outcome(), q.odds())).toList();
            Bet bet = new Bet(betId, userId, idempotencyKey, stake, totalOdds, potentialPayout, selections);
            BetPlacedEvent event = new BetPlacedEvent(betId, userId, stake, totalOdds, potentialPayout,
                    Instant.now(), quotes.stream().map(q -> new BetPlacedEvent.SelectionSnapshot(
                    q.eventId(), q.id(), q.marketName(), q.outcome(), q.odds())).toList());
            return toView(persistenceService.saveAndCreateOutbox(bet, event));
        } catch (RuntimeException ex) {
            try { walletClient.release(userId, betId, stake); }
            catch (RuntimeException compensationFailure) { ex.addSuppressed(compensationFailure); }
            throw ex;
        }
    }

    public List<BettingDtos.BetView> history(UUID userId) {
        return betRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId).stream().map(this::toView).toList();
    }

    private BettingDtos.BetView toView(Bet bet) {
        return new BettingDtos.BetView(bet.getId(), bet.getUserId(), bet.getStake(), bet.getTotalOdds(),
                bet.getPotentialPayout(), bet.getStatus(), bet.getCreatedAt(), bet.getSelections().stream()
                .map(s -> new BettingDtos.BetSelectionView(s.getEventId(), s.getSelectionId(), s.getMarketName(), s.getOutcome(), s.getOddsAtPlacement()))
                .toList());
    }

    private void validateIdempotencyKey(String key) {
        if (key == null || key.isBlank() || key.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key header (1-100 characters) is required");
        }
    }
}
