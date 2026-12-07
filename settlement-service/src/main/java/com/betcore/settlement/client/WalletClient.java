package com.betcore.settlement.client;

import org.springframework.beans.factory.annotation.Value;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Component
public class WalletClient {
    private final RestClient client;
    public WalletClient(RestClient.Builder builder, @Value("${clients.wallet-url:http://localhost:8282}") String url) {
        this.client = builder.baseUrl(url).build();
    }
    @Retry(name = "wallet")
    public void payout(UUID userId, UUID betId, BigDecimal amount) {
        client.post().uri("/internal/wallets/{userId}/payout", userId)
                .body(Map.of("amount", amount, "referenceId", betId + ":PAYOUT"))
                .retrieve().toBodilessEntity();
    }
}
