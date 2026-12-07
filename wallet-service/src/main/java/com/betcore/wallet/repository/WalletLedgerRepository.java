package com.betcore.wallet.repository;

import com.betcore.wallet.domain.WalletLedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WalletLedgerRepository extends JpaRepository<WalletLedgerEntry, UUID> {
    Optional<WalletLedgerEntry> findByReferenceId(String referenceId);
    List<WalletLedgerEntry> findTop50ByUserIdOrderByCreatedAtDesc(UUID userId);
}
