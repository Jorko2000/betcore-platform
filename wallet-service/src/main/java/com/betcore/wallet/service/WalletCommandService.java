package com.betcore.wallet.service;

import com.betcore.wallet.api.WalletDtos;
import com.betcore.wallet.domain.Wallet;
import com.betcore.wallet.domain.WalletLedgerEntry;
import com.betcore.wallet.repository.WalletLedgerRepository;
import com.betcore.wallet.repository.WalletRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
public class WalletCommandService {
    private final WalletRepository walletRepository;
    private final WalletLedgerRepository ledgerRepository;

    public WalletCommandService(WalletRepository walletRepository, WalletLedgerRepository ledgerRepository) {
        this.walletRepository = walletRepository;
        this.ledgerRepository = ledgerRepository;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "wallet-balance", key = "#p0")
    public WalletDtos.BalanceResponse getBalance(UUID userId) {
        Wallet wallet = walletRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found; create it with a demo credit first"));
        return new WalletDtos.BalanceResponse(userId, wallet.getAvailableBalance(), "DEMO", wallet.getVersion());
    }

    @Transactional
    @CacheEvict(cacheNames = "wallet-balance", key = "#p0")
    public WalletDtos.BalanceResponse demoCredit(UUID userId, WalletDtos.AmountRequest request) {
        validateReference(request.referenceId());
        BigDecimal amount = money(request.amount());
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId).orElseGet(() -> walletRepository.save(new Wallet(userId)));
        if (wasAlreadyApplied(userId, request.referenceId(), "DEMO_CREDIT", amount)) return toResponse(wallet);
        wallet.credit(amount);
        walletRepository.save(wallet);
        ledgerRepository.save(new WalletLedgerEntry(userId, request.referenceId(), "DEMO_CREDIT", amount, wallet.getAvailableBalance()));
        return toResponse(wallet);
    }

    @Transactional
    @CacheEvict(cacheNames = "wallet-balance", key = "#p0")
    public WalletDtos.BalanceResponse reserve(UUID userId, WalletDtos.AmountRequest request) {
        return apply(userId, request, "STAKE_RESERVE", false);
    }

    @Transactional
    @CacheEvict(cacheNames = "wallet-balance", key = "#p0")
    public WalletDtos.BalanceResponse release(UUID userId, WalletDtos.AmountRequest request) {
        return apply(userId, request, "STAKE_RELEASE", true);
    }

    @Transactional
    @CacheEvict(cacheNames = "wallet-balance", key = "#p0")
    public WalletDtos.BalanceResponse payout(UUID userId, WalletDtos.AmountRequest request) {
        return apply(userId, request, "BET_PAYOUT", true);
    }

    private WalletDtos.BalanceResponse apply(UUID userId, WalletDtos.AmountRequest request, String operation, boolean credit) {
        validateReference(request.referenceId());
        BigDecimal amount = money(request.amount());
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found"));
        if (wasAlreadyApplied(userId, request.referenceId(), operation, amount)) return toResponse(wallet);
        if (credit) {
            wallet.credit(amount);
        } else {
            if (wallet.getAvailableBalance().compareTo(amount) < 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient demo balance");
            }
            wallet.debit(amount);
        }
        walletRepository.save(wallet);
        ledgerRepository.save(new WalletLedgerEntry(userId, request.referenceId(), operation, amount, wallet.getAvailableBalance()));
        return toResponse(wallet);
    }

    @Transactional(readOnly = true)
    public BigDecimal ledgerBalance(UUID userId) {
        return walletRepository.findById(userId).map(w -> walletRepository.calculateLedgerBalance(userId))
                .orElse(BigDecimal.ZERO.setScale(2));
    }


    private boolean wasAlreadyApplied(UUID userId, String referenceId, String operation, BigDecimal amount) {
        var existing = ledgerRepository.findByReferenceId(referenceId);
        if (existing.isEmpty()) return false;
        WalletLedgerEntry previous = existing.get();
        boolean sameCommand = previous.getUserId().equals(userId)
                && previous.getOperation().equals(operation)
                && previous.getAmount().compareTo(amount) == 0;
        if (!sameCommand) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "referenceId has already been used for a different wallet command");
        }
        return true;
    }

    private WalletDtos.BalanceResponse currentBalance(UUID userId) {
        return walletRepository.findById(userId).map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found"));
    }

    private WalletDtos.BalanceResponse toResponse(Wallet wallet) {
        return new WalletDtos.BalanceResponse(wallet.getUserId(), wallet.getAvailableBalance(), "DEMO", wallet.getVersion());
    }

    private BigDecimal money(BigDecimal amount) {
        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must have at most two decimal places", ex);
        }
    }

    private void validateReference(String reference) {
        if (reference == null || reference.isBlank() || reference.length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A referenceId of 1-120 characters is required");
        }
    }
}
