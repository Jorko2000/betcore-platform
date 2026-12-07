package com.betcore.betting.service;

import com.betcore.betting.client.SportsbookClient;
import com.betcore.betting.client.WalletClient;
import com.betcore.betting.domain.Bet;
import com.betcore.betting.repository.BetRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BetCommandServiceTest {
    @Mock BetRepository betRepository;
    @Mock SportsbookClient sportsbookClient;
    @Mock WalletClient walletClient;
    @Mock OddsCalculator oddsCalculator;
    @Mock BetPersistenceService persistenceService;
    @Mock IdempotencyLockService idempotencyLock;
    @InjectMocks BetCommandService service;

    @Test
    void repeatedIdempotencyKeyReturnsOriginalBetWithoutReservingStakeAgain() {
        UUID userId = UUID.randomUUID();
        String key = "retry-001";
        Bet existing = new Bet(UUID.randomUUID(), userId, key, new BigDecimal("10.00"),
                new BigDecimal("1.8500"), new BigDecimal("18.50"), List.of());
        when(idempotencyLock.acquire(userId, key, org.mockito.ArgumentMatchers.anyString())).thenReturn(true);
        when(betRepository.findByUserIdAndIdempotencyKey(userId, key)).thenReturn(Optional.of(existing));

        var result = service.place(userId, key,
                new com.betcore.betting.api.BettingDtos.CreateBetRequest(new BigDecimal("10.00"), List.of()));

        assertEquals(existing.getId(), result.id());
        verify(idempotencyLock).release(userId, key, org.mockito.ArgumentMatchers.anyString());
        verify(walletClient, never()).reserve(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(sportsbookClient, never()).getQuote(org.mockito.ArgumentMatchers.any());
        verify(persistenceService, never()).saveAndCreateOutbox(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }
}
