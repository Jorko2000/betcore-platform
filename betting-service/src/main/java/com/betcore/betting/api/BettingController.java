package com.betcore.betting.api;

import com.betcore.betting.service.BetCommandService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bets")
public class BettingController {
    private final BetCommandService service;
    public BettingController(BetCommandService service) { this.service = service; }

    @PostMapping
    public BettingDtos.BetView place(@RequestHeader("X-Demo-User-Id") UUID userId,
                                     @RequestHeader("Idempotency-Key") String idempotencyKey,
                                     @Valid @RequestBody BettingDtos.CreateBetRequest request) {
        return service.place(userId, idempotencyKey, request);
    }

    @GetMapping
    public List<BettingDtos.BetView> history(@RequestHeader("X-Demo-User-Id") UUID userId) {
        return service.history(userId);
    }
}
