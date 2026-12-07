package com.betcore.betting.client;

import com.betcore.betting.api.BettingDtos;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Component
public class SportsbookClient {
    private final RestClient client;
    public SportsbookClient(@Qualifier("sportsbookRestClient") RestClient sportsbookRestClient) { this.client = sportsbookRestClient; }

    @CircuitBreaker(name = "sportsbook", fallbackMethod = "quoteFallback")
    public BettingDtos.SelectionQuote getQuote(UUID selectionId) {
        try {
            return client.get().uri("/api/v1/selections/{id}", selectionId).retrieve().body(BettingDtos.SelectionQuote.class);
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Sportsbook quote service is unavailable", ex);
        }
    }

    private BettingDtos.SelectionQuote quoteFallback(UUID selectionId, Throwable cause) {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Sportsbook circuit is open or quote service failed", cause);
    }
}
