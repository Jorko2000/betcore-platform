package com.betcore.betting.client;

import com.betcore.betting.api.BettingDtos;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class WalletClient {
    private final RestClient client;
    public WalletClient(@Qualifier("walletRestClient") RestClient walletRestClient) { this.client = walletRestClient; }

    @Retry(name = "wallet")
    public void reserve(UUID userId, UUID betId, BigDecimal stake) {
        client.post().uri("/internal/wallets/{userId}/reserve", userId)
                .body(new BettingDtos.AmountRequest(stake, betId + ":RESERVE"))
                .retrieve().toBodilessEntity();
    }
    @Retry(name = "wallet")
    public void release(UUID userId, UUID betId, BigDecimal stake) {
        client.post().uri("/internal/wallets/{userId}/release", userId)
                .body(new BettingDtos.AmountRequest(stake, betId + ":RELEASE"))
                .retrieve().toBodilessEntity();
    }
}
