package com.betcore.wallet.api;

import com.betcore.wallet.domain.WalletLedgerEntry;
import com.betcore.wallet.repository.WalletLedgerRepository;
import com.betcore.wallet.service.WalletCommandService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/wallet")
public class WalletController {
    private final WalletCommandService service;
    private final WalletLedgerRepository ledgerRepository;

    public WalletController(WalletCommandService service, WalletLedgerRepository ledgerRepository) {
        this.service = service;
        this.ledgerRepository = ledgerRepository;
    }

    @GetMapping("/{userId}")
    public WalletDtos.BalanceResponse balance(@PathVariable UUID userId) { return service.getBalance(userId); }

    // Fictional balance top-up for local demonstrations only. This is not a payment integration.
    @PostMapping("/{userId}/demo-credit")
    public WalletDtos.BalanceResponse demoCredit(@PathVariable UUID userId, @Valid @RequestBody WalletDtos.AmountRequest request) {
        return service.demoCredit(userId, request);
    }

    @GetMapping("/{userId}/ledger")
    public WalletDtos.WalletDetails ledger(@PathVariable UUID userId) {
        var balance = service.getBalance(userId);
        var entries = ledgerRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(e -> new WalletDtos.LedgerEntryView(e.getReferenceId(), e.getOperation(), e.getAmount(), e.getBalanceAfter(), e.getCreatedAt()))
                .toList();
        return new WalletDtos.WalletDetails(balance, entries);
    }
}
