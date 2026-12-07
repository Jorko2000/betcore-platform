package com.betcore.wallet.api;

import com.betcore.wallet.service.WalletCommandService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.math.BigDecimal;

@RestController
@RequestMapping("/internal/wallets")
public class InternalWalletController {
    private final WalletCommandService service;
    public InternalWalletController(WalletCommandService service) { this.service = service; }

    // These endpoints are intended for the private Docker network only.
    @GetMapping("/{userId}/ledger-balance")
    public BigDecimal ledgerBalance(@PathVariable UUID userId) { return service.ledgerBalance(userId); }

    @PostMapping("/{userId}/reserve")
    public WalletDtos.BalanceResponse reserve(@PathVariable UUID userId, @Valid @RequestBody WalletDtos.AmountRequest request) {
        return service.reserve(userId, request);
    }
    @PostMapping("/{userId}/release")
    public WalletDtos.BalanceResponse release(@PathVariable UUID userId, @Valid @RequestBody WalletDtos.AmountRequest request) {
        return service.release(userId, request);
    }
    @PostMapping("/{userId}/payout")
    public WalletDtos.BalanceResponse payout(@PathVariable UUID userId, @Valid @RequestBody WalletDtos.AmountRequest request) {
        return service.payout(userId, request);
    }
}
