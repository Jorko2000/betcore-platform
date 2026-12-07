package com.betcore.sportsbook.repository;

import com.betcore.sportsbook.domain.MarketSelection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MarketSelectionRepository extends JpaRepository<MarketSelection, UUID> {
    List<MarketSelection> findAllByEventIdOrderByMarketNameAscOutcomeAsc(UUID eventId);
    List<MarketSelection> findAllByEventIdIn(List<UUID> eventIds);
    Optional<MarketSelection> findByIdAndEventId(UUID id, UUID eventId);
}
